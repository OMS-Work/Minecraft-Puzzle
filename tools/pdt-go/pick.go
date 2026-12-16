// Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
package main

import (
	"archive/zip"
	"encoding/json"
	"fmt"
	"io"
	"os"
	"path/filepath"
	"regexp"
	"sort"
	"strconv"
	"strings"
)

type pickedMod struct {
	ID        string `json:"id"`
	Version   string `json:"version"`
	Platform  string `json:"platform"`
	Minecraft string `json:"minecraft"`
	Name      string `json:"name"`
	Jar       string `json:"jar,omitempty"`
}

var (
	reTomlModID   = regexp.MustCompile(`(?m)^\s*modId\s*=\s*"([^"]+)"`)
	reTomlVersion = regexp.MustCompile(`(?m)^\s*version\s*=\s*"([^"]+)"`)
	reTomlDisplay = regexp.MustCompile(`(?m)^\s*displayName\s*=\s*"([^"]*)"`)
	reTomlBlock   = regexp.MustCompile(`(?s)\[\[dependencies\.[^\]]+\]\](.*?)(?:\n\[\[|\z)`)
	reTomlRange   = regexp.MustCompile(`versionRange\s*=\s*"([^"]*)"`)
	reTomlMCID    = regexp.MustCompile(`modId\s*=\s*"minecraft"`)
	reMCInterval  = regexp.MustCompile(`([\[\]()])\s*([0-9][0-9.]*)\s*,\s*([0-9][0-9.]*)?\s*([\[\]()])`)
	reNumbers     = regexp.MustCompile(`\d+`)
)

func jarMeta(jar string) *pickedMod {
	zr, err := zip.OpenReader(jar)
	if err != nil {
		return nil
	}
	defer zr.Close()
	read := func(name string) ([]byte, bool) {
		for _, f := range zr.File {
			if f.Name == name {
				rc, err := f.Open()
				if err != nil {
					return nil, false
				}
				data, err := io.ReadAll(rc)
				rc.Close()
				if err != nil {
					return nil, false
				}
				return data, true
			}
		}
		return nil, false
	}
	if data, ok := read("fabric.mod.json"); ok {
		var meta map[string]any
		if json.Unmarshal(data, &meta) == nil {
			mc := ""
			if dep, ok := meta["depends"].(map[string]any); ok {
				if v, ok := dep["minecraft"]; ok {
					mc = fmt.Sprint(v)
				}
			}
			id := fmt.Sprint(meta["id"])
			if id == "<nil>" {
				return nil
			}
			name := fmt.Sprint(meta["name"])
			if name == "<nil>" || name == "" {
				name = id
			}
			ver := fmt.Sprint(meta["version"])
			if ver == "<nil>" {
				ver = "?"
			}
			return &pickedMod{ID: id, Version: ver, Platform: "fabric", Minecraft: mc, Name: name}
		}
	}
	for _, entry := range []struct{ file, platform string }{
		{"META-INF/neoforge.mods.toml", "neoforge"},
		{"META-INF/mods.toml", "forge"},
	} {
		data, ok := read(entry.file)
		if !ok {
			continue
		}
		text := string(data)
		idm := reTomlModID.FindStringSubmatch(text)
		if idm == nil {
			return nil
		}
		id := idm[1]
		ver := "?"
		if m := reTomlVersion.FindStringSubmatch(text); m != nil {
			ver = m[1]
		}
		name := id
		if m := reTomlDisplay.FindStringSubmatch(text); m != nil && m[1] != "" {
			name = m[1]
		}
		var ranges []string
		for _, block := range reTomlBlock.FindAllStringSubmatch(text, -1) {
			if !reTomlMCID.MatchString(block[1]) {
				continue
			}
			for _, rm := range reTomlRange.FindAllStringSubmatch(block[1], -1) {
				ranges = append(ranges, rm[1])
			}
		}
		return &pickedMod{ID: id, Version: ver, Platform: entry.platform,
			Minecraft: strings.Join(ranges, " "), Name: name}
	}
	return nil
}

func existingModIDs() map[string]bool {
	ids := map[string]bool{}
	_ = filepath.Walk(filepath.Join(root, "matrix", "mods"), func(path string, info os.FileInfo, err error) error {
		if err != nil || info == nil || info.IsDir() || !strings.HasSuffix(strings.ToLower(path), ".jar") {
			return nil
		}
		if m := jarMeta(path); m != nil && m.ID != "" {
			ids[strings.ToLower(m.ID)] = true
		}
		return nil
	})
	return ids
}

func verTuple(s string) []int {
	parts := reNumbers.FindAllString(s, 3)
	out := make([]int, 0, 3)
	for _, p := range parts {
		n, _ := strconv.Atoi(p)
		out = append(out, n)
	}
	if len(out) == 0 {
		return []int{0}
	}
	return out
}

func cmpVer(a, b []int) int {
	n := len(a)
	if len(b) > n {
		n = len(b)
	}
	for i := 0; i < n; i++ {
		ai, bi := 0, 0
		if i < len(a) {
			ai = a[i]
		}
		if i < len(b) {
			bi = b[i]
		}
		if ai < bi {
			return -1
		}
		if ai > bi {
			return 1
		}
	}
	return 0
}

func covers1211(mc string) bool {
	if strings.Contains(mc, "1.21.1") {
		return true
	}
	target := []int{1, 21, 1}
	for _, m := range reMCInterval.FindAllStringSubmatch(mc, -1) {
		lower := verTuple(m[2])
		upper := []int{999}
		if m[3] != "" {
			upper = verTuple(m[3])
		}
		if cmpVer(lower, target) <= 0 && cmpVer(target, upper) < 0 {
			return true
		}
	}
	return strings.Contains(mc, ">1.21.1") || strings.Contains(mc, ">1.21")
}

func is1211(meta *pickedMod, jar string) bool {
	mc := strings.TrimSpace(meta.Minecraft)
	if mc == "" {
		return strings.Contains(jar, "1.21.1")
	}
	return covers1211(mc)
}

func cmdPick(argv []string) int {
	fs := newFlagSet("pick")
	var pools multiFlag
	fs.Var(&pools, "pool", "mod pool directory (repeatable)")
	limit := fs.Int("limit", 15, "max candidates")
	copyJars := fs.Bool("copy", false, "copy candidates into matrix/mods/<platform>/")
	asJSON := fs.Bool("json", false, "print JSON")
	skipFile := fs.String("skip-file", "", "file with mod ids to skip")
	if err := fs.Parse(argv); err != nil {
		return 2
	}
	poolPaths := []string(pools)
	if len(poolPaths) == 0 {
		home, _ := os.UserHomeDir()
		candidates := []string{
			filepath.Join(home, "Library", "Application Support", "ModrinthApp", "profiles"),
			filepath.Join(home, "AppData", "Roaming", "ModrinthApp", "profiles"),
		}
		for _, c := range candidates {
			if dirExists(c) {
				poolPaths = append(poolPaths, c)
				break
			}
		}
	}
	have := existingModIDs()
	if *skipFile != "" {
		if data, err := os.ReadFile(*skipFile); err == nil {
			for _, line := range strings.Split(string(data), "\n") {
				if s := strings.TrimSpace(line); s != "" {
					have[strings.ToLower(s)] = true
				}
			}
		}
	}
	seen := map[string]*pickedMod{}
	var order []string
	for _, pool := range poolPaths {
		if !dirExists(pool) {
			continue
		}
		_ = filepath.Walk(pool, func(path string, info os.FileInfo, err error) error {
			if err != nil || info == nil {
				return nil
			}
			if info.IsDir() || !strings.HasSuffix(strings.ToLower(path), ".jar") {
				return nil
			}
			// Equivalent to profiles/*/mods/*.jar from the Python tool.
			relp, _ := filepath.Rel(pool, path)
			parts := strings.Split(filepath.ToSlash(relp), "/")
			if len(parts) < 2 || parts[len(parts)-2] != "mods" {
				return nil
			}
			if len(seen) >= *limit {
				return filepath.SkipAll
			}
			meta := jarMeta(path)
			if meta == nil || meta.ID == "" || !is1211(meta, path) {
				return nil
			}
			key := strings.ToLower(meta.ID)
			if have[key] || seen[key] != nil {
				return nil
			}
			meta.Jar = path
			seen[key] = meta
			order = append(order, key)
			return nil
		})
		if len(seen) >= *limit {
			break
		}
	}
	candidates := make([]*pickedMod, 0, len(order))
	for _, k := range order {
		candidates = append(candidates, seen[k])
	}
	if *asJSON {
		jb, _ := json.MarshalIndent(candidates, "", "  ")
		fmt.Println(string(jb))
	} else {
		for _, m := range candidates {
			mc := m.Minecraft
			if mc == "" {
				mc = "?"
			}
			if len(mc) > 24 {
				mc = mc[:24]
			}
			fmt.Printf("%-9s %-32s %-16s %-24s %s\n", m.Platform, m.ID, m.Version, mc, filepath.Base(m.Jar))
		}
	}
	if *copyJars && len(candidates) > 0 {
		for _, m := range candidates {
			targetDir := filepath.Join(root, "matrix", "mods", m.Platform)
			if err := os.MkdirAll(targetDir, 0o755); err != nil {
				fmt.Fprintf(os.Stderr, "pdt pick: mkdir: %v\n", err)
				return 1
			}
			if err := copyFile(m.Jar, filepath.Join(targetDir, filepath.Base(m.Jar)), false); err != nil {
				fmt.Fprintf(os.Stderr, "pdt pick: copy: %v\n", err)
				return 1
			}
		}
		fmt.Printf("copied %d jars into %s\n", len(candidates), rel(filepath.Join(root, "matrix", "mods")))
	}
	// keep sort import used (stable candidate ordering helper)
	_ = sort.Strings
	return 0
}
