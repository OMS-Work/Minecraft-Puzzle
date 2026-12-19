/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package main

import (
	"archive/zip"
	"bytes"
	"os"
	"path/filepath"
	"testing"
)

func TestAnalyzeLinesBroadRules(t *testing.T) {
	lines := []string{
		"[12:00:00] [main/INFO]: [Puzzle] mod foo failed in init: boom",
		"[12:00:01] [main/ERROR]: Mod resolution encountered an incompatible mod set!",
		"[12:00:02] [main/FATAL]: [mixin/FATAL] Mixin apply for mod (unknown) failed foo.mixins.json:FooMixin",
		"[12:00:03] [main/WARN]: [mixin/WARN] Catching java.lang.ClassNotFoundException: com/example/Optional",
		"[12:00:03] [main/WARN]: [mixin/WARN] Error loading class: com/example/Other (java.lang.ClassNotFoundException: x)",
		"java.lang.VerifyError: Bad type on operand stack",
		"java.lang.OutOfMemoryError: Java heap space",
		"[12:00:04] [Worker/ERROR]: Couldn't parse recipe foo:bar",
		"[12:00:05] [main/WARN]: Can't keep up! Running 2500ms behind",
		"[12:00:06] [main/INFO]: Done (12.345s)! For help, type \"help\"",
		"[12:00:08] [main/INFO]: [Puzzle] stub hit: mod=foo stub=net/neoforged/neoforge/common/Foo#bar()V calls=3",
		"[12:00:09] [main/INFO]: [Puzzle] stub hit: mod=unknown stub=net/neoforged/neoforge/common/Bar#baz(I)Z calls=1",
		"[12:00:07] [main/INFO]: just chatter that should be skipped",
	}
	a := newAnalyzer()
	analyzeLines(a, lines, "server.log", "server", kindMinecraft)

	cats := map[string]int{}
	for _, k := range a.order {
		it := a.entries[k]
		cats[it.Category] += it.Count
	}
	want := map[string]int{
		"ModInitFailed":    1,
		"LoaderDependency": 1,
		"MixinError":       1,
		"MixinProbe":       2,
		"LinkageError":     1,
		"JvmError":         1,
		"DataPackParse":    1,
		"TickLag":          1,
		"StartupTime":      1,
		"StubHit":          2,
		"Error":            0,
	}
	for cat, n := range want {
		if cats[cat] != n {
			t.Errorf("category %s = %d, want %d", cat, cats[cat], n)
		}
	}
}

func TestAnalyzerMergeDeterministic(t *testing.T) {
	a1 := newAnalyzer()
	a1.add(issueKey{"P1", "MixinError", "server", "", "boom"}, "first", "a.log", 3)
	a2 := newAnalyzer()
	a2.add(issueKey{"P1", "MixinError", "server", "", "boom"}, "second", "b.log", 9)
	a2.add(issueKey{"P0", "ModInitFailed", "server", "foo", "bad"}, "x", "b.log", 10)
	a := newAnalyzer()
	a.merge(a1)
	a.merge(a2)
	if len(a.order) != 2 {
		t.Fatalf("order len = %d, want 2", len(a.order))
	}
	it := a.entries[issueKey{"P1", "MixinError", "server", "", "boom"}]
	if it.Count != 2 || it.FirstSeen != "a.log:3" || len(it.Samples) != 2 || it.Samples[0] != "first" {
		t.Fatalf("merged issue = %+v", it)
	}
}

func syntheticClass(name string) []byte {
	var b bytes.Buffer
	b.Write([]byte{0xCA, 0xFE, 0xBA, 0xBE, 0, 0, 0, 61})
	b.Write([]byte{0, 3}) // constant_pool_count = 3
	b.WriteByte(1)        // Utf8
	ln := len(name)
	b.WriteByte(byte(ln >> 8))
	b.WriteByte(byte(ln))
	b.WriteString(name)
	b.WriteByte(7) // Class -> #1
	b.Write([]byte{0, 1})
	return b.Bytes()
}

func TestScanNestedJar(t *testing.T) {
	var inner bytes.Buffer
	zw := zip.NewWriter(&inner)
	w, _ := zw.Create("net/neoforged/Inner.class")
	w.Write(syntheticClass("net/neoforged/InnerApi"))
	zw.Close()

	var outer bytes.Buffer
	zw2 := zip.NewWriter(&outer)
	w, _ = zw2.Create("net/neoforged/Outer.class")
	w.Write(syntheticClass("net/neoforged/OuterApi"))
	w, _ = zw2.Create("META-INF/jars/inner.jar")
	w.Write(inner.Bytes())
	zw2.Close()

	zr, err := zip.NewReader(bytes.NewReader(outer.Bytes()), int64(outer.Len()))
	if err != nil {
		t.Fatal(err)
	}
	res := newMissingScanResult()
	have := map[string]struct{}{"net/neoforged/OuterApi": {}}
	scanZipReader(zr, "outer.jar", []string{"net/neoforged/"}, have, true, 0, res)
	if res.classesScanned != 2 || res.nestedJars != 1 {
		t.Fatalf("classes=%d nested=%d", res.classesScanned, res.nestedJars)
	}
	if len(res.missing["net/neoforged/InnerApi"]) != 1 {
		t.Fatalf("missing = %v", res.missing)
	}
	if _, ok := res.missing["net/neoforged/OuterApi"]; ok {
		t.Fatalf("provided class reported missing")
	}
}

func TestFindToolRefsBoundary(t *testing.T) {
	refs := findToolRefs(`url="https://x/typetools/0.6.3/jar.jar" and tools/fetch_libs.py and tools/missing.py`)
	got := map[string]bool{}
	for _, r := range refs {
		got[r] = true
	}
	if got["tools/0.6.3/typetools-0.6.3.jar"] || !got["tools/fetch_libs.py"] || !got["tools/missing.py"] {
		t.Fatalf("refs = %v", refs)
	}
}

func BenchmarkAnalyzeLog(b *testing.B) {
	data, err := os.ReadFile(filepath.Join("..", "..", "run-mixed", "logs", "latest.log"))
	if err != nil {
		b.Skip("no sample log")
	}
	lines := splitLogLines(data)
	b.ResetTimer()
	for i := 0; i < b.N; i++ {
		a := newAnalyzer()
		analyzeLines(a, lines, "latest.log", "client", kindMinecraft)
	}
}
