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
	"encoding/binary"
	"encoding/json"
	"flag"
	"fmt"
	"io"
	"os"
	"path/filepath"
	"runtime"
	"sort"
	"strings"
	"sync"
)

var apiPrefixes = []string{
	"net/neoforged/",
	"net/minecraftforge/",
	"cpw/mods/",
	"dev/architectury/",
	"dan200/",
	"net/fabricmc/",
	"org/spongepowered/",
	"dev/emi/",
}

type cpEntry struct {
	tag     byte
	utf8    string
	classIx uint16
}

func parseClassRefs(data []byte, prefixes []string) map[string]struct{} {
	refs := map[string]struct{}{}
	if len(prefixes) == 0 {
		prefixes = apiPrefixes
	}
	if len(data) < 10 || data[0] != 0xCA || data[1] != 0xFE || data[2] != 0xBA || data[3] != 0xBE {
		return refs
	}
	pos := 8
	count := int(binary.BigEndian.Uint16(data[pos : pos+2]))
	pos += 2
	pool := make([]cpEntry, count)
	i := 1
	for i < count {
		if pos >= len(data) {
			return refs
		}
		tag := data[pos]
		pos++
		pool[i].tag = tag
		switch tag {
		case 1: // Utf8
			if pos+2 > len(data) {
				return refs
			}
			ln := int(binary.BigEndian.Uint16(data[pos : pos+2]))
			pos += 2
			if pos+ln > len(data) {
				return refs
			}
			pool[i].utf8 = string(data[pos : pos+ln])
			pos += ln
		case 3, 4:
			pos += 4
		case 5, 6:
			pos += 8
			i++
		case 7: // Class
			if pos+2 > len(data) {
				return refs
			}
			pool[i].classIx = binary.BigEndian.Uint16(data[pos : pos+2])
			pos += 2
		case 8, 16, 19, 20:
			pos += 2
		case 9, 10, 11, 12, 17, 18:
			pos += 4
		case 15:
			pos += 3
		default:
			return refs
		}
		i++
	}
	for idx := 1; idx < count; idx++ {
		if pool[idx].tag != 7 {
			continue
		}
		ni := int(pool[idx].classIx)
		if ni <= 0 || ni >= count || pool[ni].tag != 1 {
			continue
		}
		name := pool[ni].utf8
		for _, p := range prefixes {
			if strings.HasPrefix(name, p) {
				refs[name] = struct{}{}
				break
			}
		}
	}
	return refs
}

func jarClassNames(path string) (map[string]struct{}, error) {
	out := map[string]struct{}{}
	zr, err := zip.OpenReader(path)
	if err != nil {
		return out, err
	}
	defer zr.Close()
	for _, f := range zr.File {
		if strings.HasSuffix(f.Name, ".class") {
			out[strings.TrimSuffix(f.Name, ".class")] = struct{}{}
		}
	}
	return out, nil
}

func providedClasses(extraGameJars []string, warnings *[]string) map[string]struct{} {
	have := map[string]struct{}{}
	jars := []string{
		filepath.Join(root, "build", "puzzle.jar"),
		filepath.Join(root, "build", "plus-shim.jar"),
		filepath.Join(root, "puzzle.jar"),
		filepath.Join(root, "plus-shim.jar"),
		filepath.Join(root, "matrix", "packs", "mixed", "game", ".puzzle", "game", "minecraft-1.21.1-mojmap.jar"),
		filepath.Join(root, "run-mixed", ".puzzle", "game", "minecraft-1.21.1-mojmap.jar"),
		filepath.Join(root, "run-test", ".puzzle", "game", "minecraft-1.21.1-mojmap.jar"),
	}
	if libs, _ := filepath.Glob(filepath.Join(root, "libs", "*.jar")); len(libs) > 0 {
		jars = append(jars, libs...)
	}
	for _, pat := range []string{
		filepath.Join(root, "run-*", ".puzzle", "game", "minecraft-*-mojmap.jar"),
		filepath.Join(root, "matrix", "packs", "*", "game", ".puzzle", "game", "minecraft-*-mojmap.jar"),
	} {
		if ms, _ := filepath.Glob(pat); len(ms) > 0 {
			jars = append(jars, ms...)
		}
	}
	if mj := findMojmapJar(); mj != "" {
		jars = append(jars, mj)
	}
	jars = append(jars, extraGameJars...)
	if !fileExists(filepath.Join(root, "build", "puzzle.jar")) {
		if warnings != nil {
			*warnings = append(*warnings, "build/puzzle.jar missing; provided class set may be incomplete")
		}
	}
	if libs, _ := filepath.Glob(filepath.Join(root, "libs", "*.jar")); len(libs) == 0 && warnings != nil && fileExists(filepath.Join(root, "tools", "fetch_libs.py")) {
		*warnings = append(*warnings, "libs/*.jar missing; run tools/fetch_libs.py for accurate provided classes (bundled APIs such as Mixin show up as missing)")
	}
	foundGameJar := false
	for _, j := range jars {
		if !fileExists(j) {
			continue
		}
		if strings.Contains(strings.ToLower(filepath.Base(j)), "mojmap") {
			foundGameJar = true
		}
		names, err := jarClassNames(j)
		if err != nil {
			if warnings != nil {
				*warnings = append(*warnings, fmt.Sprintf("cannot read provided jar %s: %v", rel(j), err))
			}
			continue
		}
		for n := range names {
			have[n] = struct{}{}
		}
	}
	if !foundGameJar && warnings != nil {
		*warnings = append(*warnings, "no minecraft mojmap jar found; game classes may be counted as missing (pass --game-jar)")
	}
	return have
}

type missingScanResult struct {
	missing        map[string]map[string]struct{}
	jarsScanned    int
	classesScanned int
	nestedJars     int
	warnings       []string
}

func newMissingScanResult() *missingScanResult {
	return &missingScanResult{missing: map[string]map[string]struct{}{}}
}

func (r *missingScanResult) addMissing(ref, label string) {
	m := r.missing[ref]
	if m == nil {
		m = map[string]struct{}{}
		r.missing[ref] = m
	}
	m[label] = struct{}{}
}

func scanZipReader(zr *zip.Reader, label string, prefixes []string, have map[string]struct{}, allowNested bool, depth int, res *missingScanResult) {
	for _, f := range zr.File {
		if f.FileInfo().IsDir() {
			continue
		}
		name := f.Name
		if strings.HasSuffix(name, ".class") {
			rc, err := f.Open()
			if err != nil {
				res.warnings = append(res.warnings, fmt.Sprintf("%s!%s: %v", label, name, err))
				continue
			}
			data, err := io.ReadAll(rc)
			rc.Close()
			if err != nil {
				res.warnings = append(res.warnings, fmt.Sprintf("%s!%s: %v", label, name, err))
				continue
			}
			res.classesScanned++
			for ref := range parseClassRefs(data, prefixes) {
				if _, ok := have[ref]; ok {
					continue
				}
				res.addMissing(ref, label)
			}
			continue
		}
		if !allowNested || depth >= 3 || !strings.HasSuffix(strings.ToLower(name), ".jar") {
			continue
		}
		if !strings.HasPrefix(name, "META-INF/jars/") && !strings.HasPrefix(name, "META-INF/jarjar/") {
			continue
		}
		rc, err := f.Open()
		if err != nil {
			res.warnings = append(res.warnings, fmt.Sprintf("%s!%s: %v", label, name, err))
			continue
		}
		data, err := io.ReadAll(rc)
		rc.Close()
		if err != nil {
			res.warnings = append(res.warnings, fmt.Sprintf("%s!%s: %v", label, name, err))
			continue
		}
		inner, err := zip.NewReader(bytes.NewReader(data), int64(len(data)))
		if err != nil {
			res.warnings = append(res.warnings, fmt.Sprintf("skip unreadable nested jar %s!/%s: %v", label, name, err))
			continue
		}
		res.nestedJars++
		scanZipReader(inner, label+"!/"+filepath.Base(name), prefixes, have, allowNested, depth+1, res)
	}
}

func cmdMissing(argv []string) int {
	fs := newFlagSet("missing")
	limit := fs.Int("limit", 60, "max entries printed to markdown/stdout")
	modsArg := fs.String("mods", "matrix/mods", "directory of mod jars to scan (defaults to run-mixed/mods when matrix/mods is absent)")
	var gameJars multiFlag
	fs.Var(&gameJars, "game-jar", "extra game/library jar to treat as provided (repeatable)")
	var prefixFlags multiFlag
	fs.Var(&prefixFlags, "prefix", "API class prefix to track, e.g. net/neoforged/ (repeatable; replaces defaults)")
	workers := fs.Int("workers", runtime.NumCPU(), "parallel jar scan workers")
	noNested := fs.Bool("no-nested", false, "do not scan nested jars (META-INF/jars, META-INF/jarjar)")
	outDir := fs.String("out", filepath.Join(root, "matrix"), "output directory")
	asJSON := fs.Bool("json", false, "print JSON report to stdout")
	if err := fs.Parse(argv); err != nil {
		return 2
	}
	prefixes := []string(prefixFlags)
	if len(prefixes) == 0 {
		prefixes = apiPrefixes
	}
	for i, p := range prefixes {
		if p != "" && !strings.HasSuffix(p, "/") {
			prefixes[i] = p + "/"
		}
	}
	var warnings []string
	modsDir := *modsArg
	if !filepath.IsAbs(modsDir) {
		modsDir = filepath.Join(root, modsDir)
	}
	modsExplicit := false
	fs.Visit(func(f *flag.Flag) {
		if f.Name == "mods" {
			modsExplicit = true
		}
	})
	if info, err := os.Stat(modsDir); err != nil || !info.IsDir() {
		if !modsExplicit {
			fallback := filepath.Join(root, "run-mixed", "mods")
			if fi, ferr := os.Stat(fallback); ferr == nil && fi.IsDir() {
				modsDir = fallback
			} else {
				fmt.Fprintf(os.Stderr, "pdt missing: mods directory not found: %s (pass --mods <dir>)\n", modsDir)
				return 1
			}
		} else {
			fmt.Fprintf(os.Stderr, "pdt missing: mods directory not found: %s\n", modsDir)
			return 1
		}
	}
	have := providedClasses(gameJars, &warnings)
	var jarPaths []string
	err := filepath.Walk(modsDir, func(path string, info os.FileInfo, err error) error {
		if err != nil {
			return err
		}
		if info != nil && !info.IsDir() && strings.HasSuffix(strings.ToLower(path), ".jar") {
			jarPaths = append(jarPaths, path)
		}
		return nil
	})
	if err != nil {
		fmt.Fprintf(os.Stderr, "pdt missing: walk %s: %v\n", modsDir, err)
		return 1
	}
	sort.Strings(jarPaths)
	if len(jarPaths) == 0 {
		fmt.Fprintf(os.Stderr, "pdt missing: no .jar files found in %s\n", modsDir)
		return 1
	}
	w := *workers
	if w < 1 {
		w = 1
	}
	if w > len(jarPaths) {
		w = len(jarPaths)
	}
	results := make([]*missingScanResult, len(jarPaths))
	jobs := make(chan int)
	var wg sync.WaitGroup
	for wi := 0; wi < w; wi++ {
		wg.Add(1)
		go func() {
			defer wg.Done()
			for idx := range jobs {
				path := jarPaths[idx]
				res := newMissingScanResult()
				zr, err := zip.OpenReader(path)
				if err != nil {
					res.warnings = append(res.warnings, fmt.Sprintf("skip unreadable jar %s: %v", rel(path), err))
					results[idx] = res
					continue
				}
				res.jarsScanned++
				scanZipReader(&zr.Reader, filepath.Base(path), prefixes, have, !*noNested, 0, res)
				zr.Close()
				results[idx] = res
			}
		}()
	}
	for i := range jarPaths {
		jobs <- i
	}
	close(jobs)
	wg.Wait()

	missing := map[string]map[string]struct{}{}
	jarsScanned := 0
	classesScanned := 0
	nestedJars := 0
	for _, res := range results {
		if res == nil {
			continue
		}
		jarsScanned += res.jarsScanned
		classesScanned += res.classesScanned
		nestedJars += res.nestedJars
		warnings = append(warnings, res.warnings...)
		for ref, set := range res.missing {
			dst := missing[ref]
			if dst == nil {
				dst = map[string]struct{}{}
				missing[ref] = dst
			}
			for label := range set {
				dst[label] = struct{}{}
			}
		}
	}
	for _, wmsg := range warnings {
		fmt.Fprintf(os.Stderr, "pdt missing: warning: %s\n", wmsg)
	}

	type row struct {
		Ref  string
		Jars []string
	}
	rows := make([]row, 0, len(missing))
	for ref, set := range missing {
		jars := make([]string, 0, len(set))
		for j := range set {
			jars = append(jars, j)
		}
		sort.Strings(jars)
		rows = append(rows, row{ref, jars})
	}
	sort.Slice(rows, func(i, j int) bool {
		if len(rows[i].Jars) != len(rows[j].Jars) {
			return len(rows[i].Jars) > len(rows[j].Jars)
		}
		return rows[i].Ref < rows[j].Ref
	})

	if err := os.MkdirAll(*outDir, 0o755); err != nil {
		fmt.Fprintf(os.Stderr, "pdt missing: mkdir: %v\n", err)
		return 1
	}
	var md strings.Builder
	md.WriteString("# Missing API classes (referenced by mod jars)\n\n")
	fmt.Fprintf(&md, "- mods_dir: `%s`\n", rel(modsDir))
	fmt.Fprintf(&md, "- jars_scanned: %d\n", jarsScanned)
	fmt.Fprintf(&md, "- nested_jars_scanned: %d\n", nestedJars)
	fmt.Fprintf(&md, "- classes_scanned: %d\n", classesScanned)
	fmt.Fprintf(&md, "- provided_classes: %d\n", len(have))
	fmt.Fprintf(&md, "- warnings: %d\n\n", len(warnings))
	fmt.Fprintf(&md, "total: %d\n\n", len(rows))
	for _, w := range warnings {
		fmt.Fprintf(&md, "- warning: %s\n", w)
	}
	if len(warnings) > 0 {
		md.WriteString("\n")
	}
	printed := *limit
	if printed < 0 || printed > len(rows) {
		printed = len(rows)
	}
	for _, r := range rows[:printed] {
		fmt.Fprintf(&md, "- `%s` (used by %d): %s\n", strings.ReplaceAll(r.Ref, "/", "."),
			len(r.Jars), strings.Join(firstN(r.Jars, 3), ", "))
	}
	if err := os.WriteFile(filepath.Join(*outDir, "missing-apis.md"), []byte(md.String()), 0o644); err != nil {
		fmt.Fprintf(os.Stderr, "pdt missing: write md: %v\n", err)
		return 1
	}
	jsonOut := map[string][]string{}
	for _, r := range rows {
		jsonOut[r.Ref] = r.Jars
	}
	jb, _ := json.MarshalIndent(jsonOut, "", " ")
	if err := os.WriteFile(filepath.Join(*outDir, "missing-apis.json"), append(jb, '\n'), 0o644); err != nil {
		fmt.Fprintf(os.Stderr, "pdt missing: write json: %v\n", err)
		return 1
	}
	if *asJSON {
		type missingJSON struct {
			ModsDir        string              `json:"mods_dir"`
			JarsScanned    int                 `json:"jars_scanned"`
			NestedJars     int                 `json:"nested_jars_scanned"`
			ClassesScanned int                 `json:"classes_scanned"`
			Provided       int                 `json:"provided_classes"`
			Prefixes       []string            `json:"prefixes"`
			Warnings       []string            `json:"warnings,omitempty"`
			Missing        map[string][]string `json:"missing"`
		}
		jb, _ := json.MarshalIndent(missingJSON{
			ModsDir: rel(modsDir), JarsScanned: jarsScanned, NestedJars: nestedJars, ClassesScanned: classesScanned,
			Provided: len(have), Prefixes: prefixes, Warnings: warnings, Missing: jsonOut,
		}, "", "  ")
		fmt.Println(string(jb))
		return 0
	}
	fmt.Printf("%d missing classes in %d jars (+%d nested, %d classes scanned) -> %s\n",
		len(rows), jarsScanned, nestedJars, classesScanned, rel(filepath.Join(*outDir, "missing-apis.md")))
	for _, r := range rows[:printed] {
		fmt.Printf("%3d  %s\n", len(r.Jars), r.Ref)
	}
	return 0
}

func firstN(items []string, n int) []string {
	if len(items) <= n {
		return items
	}
	return items[:n]
}
