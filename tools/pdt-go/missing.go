// Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
package main

import (
	"archive/zip"
	"encoding/binary"
	"encoding/json"
	"flag"
	"fmt"
	"io"
	"os"
	"path/filepath"
	"sort"
	"strings"
)

var apiPrefixes = []string{
	"net/neoforged/",
	"net/minecraftforge/",
	"dev/architectury/",
	"dan200/",
}

type cpEntry struct {
	tag     byte
	utf8    string
	classIx uint16
}

func parseClassRefs(data []byte) map[string]struct{} {
	refs := map[string]struct{}{}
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
		for _, p := range apiPrefixes {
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

func providedClasses(extraGameJar string) map[string]struct{} {
	have := map[string]struct{}{}
	jars := []string{
		filepath.Join(root, "build", "puzzle.jar"),
		filepath.Join(root, "build", "plus-shim.jar"),
		filepath.Join(root, "matrix", "packs", "mixed", "game", ".puzzle", "game", "minecraft-1.21.1-mojmap.jar"),
		filepath.Join(root, "run-mixed", ".puzzle", "game", "minecraft-1.21.1-mojmap.jar"),
		filepath.Join(root, "run-test", ".puzzle", "game", "minecraft-1.21.1-mojmap.jar"),
	}
	if extraGameJar != "" {
		jars = append(jars, extraGameJar)
	}
	for _, j := range jars {
		if !fileExists(j) {
			continue
		}
		names, err := jarClassNames(j)
		if err != nil {
			continue
		}
		for n := range names {
			have[n] = struct{}{}
		}
	}
	return have
}

func cmdMissing(argv []string) int {
	fs := newFlagSet("missing")
	limit := fs.Int("limit", 60, "max entries printed to markdown/stdout")
	modsArg := fs.String("mods", "matrix/mods", "directory of mod jars to scan")
	gameJar := fs.String("game-jar", "", "extra game jar to treat as provided")
	outDir := fs.String("out", filepath.Join(root, "matrix"), "output directory")
	if err := fs.Parse(argv); err != nil {
		return 2
	}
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
	have := providedClasses(*gameJar)
	missing := map[string]map[string]struct{}{}
	err := filepath.Walk(modsDir, func(path string, info os.FileInfo, err error) error {
		if err != nil {
			return err
		}
		if info == nil || info.IsDir() || !strings.HasSuffix(strings.ToLower(path), ".jar") {
			return nil
		}
		zr, err := zip.OpenReader(path)
		if err != nil {
			return nil
		}
		defer zr.Close()
		jarName := filepath.Base(path)
		for _, f := range zr.File {
			if !strings.HasSuffix(f.Name, ".class") {
				continue
			}
			rc, err := f.Open()
			if err != nil {
				continue
			}
			data, err := io.ReadAll(rc)
			rc.Close()
			if err != nil {
				continue
			}
			for ref := range parseClassRefs(data) {
				if _, ok := have[ref]; ok {
					continue
				}
				if missing[ref] == nil {
					missing[ref] = map[string]struct{}{}
				}
				missing[ref][jarName] = struct{}{}
			}
		}
		return nil
	})
	if err != nil {
		fmt.Fprintf(os.Stderr, "pdt missing: walk %s: %v\n", modsDir, err)
		return 1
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
	md.WriteString("# Missing API classes (referenced by matrix mods)\n\n")
	fmt.Fprintf(&md, "total: %d\n\n", len(rows))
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
	fmt.Printf("%d missing classes -> %s\n", len(rows), rel(filepath.Join(*outDir, "missing-apis.md")))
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
