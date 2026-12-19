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
	"encoding/json"
	"fmt"
	"io"
	"os"
	"path/filepath"
	"regexp"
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

func defaultPoolDirs() []string {
	home, _ := os.UserHomeDir()
	appData := os.Getenv("APPDATA")
	var candidates []string
	if env := os.Getenv("PUZZLE_MOD_POOLS"); env != "" {
		for _, p := range filepath.SplitList(env) {
			if p = strings.TrimSpace(p); p != "" {
				candidates = append(candidates, p)
			}
		}
	}
	switch runtimeOS() {
	case "windows":
		if appData != "" {
			candidates = append(candidates,
				filepath.Join(appData, "ModrinthApp", "profiles"),
				filepath.Join(appData, "PrismLauncher", "instances"),
				filepath.Join(appData, "MultiMC", "instances"),
				filepath.Join(appData, ".minecraft", "mods"),
				filepath.Join(appData, "curseforge", "minecraft", "Instances"),
			)
		}
	case "darwin":
		candidates = append(candidates,
			filepath.Join(home, "Library", "Application Support", "ModrinthApp", "profiles"),
			filepath.Join(home, "Library", "Application Support", "PrismLauncher", "instances"),
			filepath.Join(home, "Library", "Application Support", "MultiMC", "instances"),
			filepath.Join(home, "Library", "Application Support", "minecraft", "mods"),
		)
	default:
		candidates = append(candidates,
			filepath.Join(home, ".local", "share", "ModrinthApp", "profiles"),
			filepath.Join(home, ".var", "app", "com.modrinth.theseus", "data", "ModrinthApp", "profiles"),
			filepath.Join(home, ".local", "share", "PrismLauncher", "instances"),
			filepath.Join(home, ".local", "share", "multimc", "instances"),
			filepath.Join(home, ".minecraft", "mods"),
		)
	}
	return candidates
}

func runtimeOS() string {
	if filepath.Separator == '\\' {
		return "windows"
	}
	if strings.Contains(os.Getenv("OSTYPE"), "darwin") || fileExists("/System/Library/CoreServices/SystemVersion.plist") {
		return "darwin"
	}
	return "linux"
}

func cmdPick(argv []string) int {
	fs := newFlagSet("pick")
	var pools multiFlag
	var platforms multiFlag
	fs.Var(&pools, "pool", "mod pool directory or profile root to scan (repeatable; env PUZZLE_MOD_POOLS also works)")
	fs.Var(&platforms, "platform", "only pick from this loader platform: fabric, neoforge, forge (repeatable)")
	limit := fs.Int("limit", 15, "max candidates")
	copyJars := fs.Bool("copy", false, "copy candidates into matrix/mods/<platform>/")
	asJSON := fs.Bool("json", false, "print JSON")
	skipFile := fs.String("skip-file", "", "file with mod ids to skip")
	if err := fs.Parse(argv); err != nil {
		return 2
	}
	var poolErrors []string
	poolPaths := []string(pools)
	explicitPool := len(poolPaths) > 0
	if !explicitPool {
		for _, c := range defaultPoolDirs() {
			if dirExists(c) {
				poolPaths = append(poolPaths, c)
			}
		}
	} else {
		valid := poolPaths[:0]
		for _, p := range poolPaths {
			if dirExists(p) {
				valid = append(valid, p)
			} else {
				poolErrors = append(poolErrors, "pool directory not found: "+p)
			}
		}
		poolPaths = valid
	}
	platformFilter := map[string]bool{}
	for _, p := range platforms {
		if v := strings.ToLower(strings.TrimSpace(p)); v != "" {
			platformFilter[v] = true
		}
	}
	if len(poolPaths) == 0 {
		fmt.Fprintln(os.Stderr, "pdt pick: no mod pool directories found")
		for _, e := range poolErrors {
			fmt.Fprintln(os.Stderr, "  - "+e)
		}
		fmt.Fprintf(os.Stderr, "  searched: %s\n", strings.Join(defaultPoolDirs(), string(os.PathListSeparator)))
		fmt.Fprintln(os.Stderr, "  hint: pass --pool <dir> or set PUZZLE_MOD_POOLS")
		return 1
	}
	for _, e := range poolErrors {
		fmt.Fprintln(os.Stderr, "pdt pick: warning: "+e)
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
	scanned := 0
	skippedExisting := 0
	skippedPlatform := 0
	skippedMC := 0
	skippedBadMeta := 0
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
			// Accept profiles/*/mods/*.jar, instances/*/minecraft/mods/*.jar, and flat mods/*.jar.
			relp, _ := filepath.Rel(pool, path)
			parts := strings.Split(filepath.ToSlash(relp), "/")
			okMods := (len(parts) >= 2 && parts[len(parts)-2] == "mods") ||
				(len(parts) == 1 && strings.EqualFold(filepath.Base(pool), "mods"))
			if !okMods {
				return nil
			}
			if len(seen) >= *limit {
				return filepath.SkipAll
			}
			scanned++
			meta := jarMeta(path)
			if meta == nil || meta.ID == "" {
				skippedBadMeta++
				return nil
			}
			if len(platformFilter) > 0 && !platformFilter[strings.ToLower(meta.Platform)] {
				skippedPlatform++
				return nil
			}
			if !is1211(meta, path) {
				skippedMC++
				return nil
			}
			key := strings.ToLower(meta.ID)
			if have[key] || seen[key] != nil {
				skippedExisting++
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
		fmt.Fprintf(os.Stderr, "pdt pick: scanned=%d candidates=%d skipped(existing=%d platform=%d mc=%d bad_meta=%d)\n",
			scanned, len(candidates), skippedExisting, skippedPlatform, skippedMC, skippedBadMeta)
	}
	if *copyJars && len(candidates) > 0 {
		for _, m := range candidates {
			targetDir := filepath.Join(root, "matrix", "mods", m.Platform)
			if err := os.MkdirAll(targetDir, 0o755); err != nil {
				fmt.Fprintf(os.Stderr, "pdt pick: mkdir %s: %v\n", targetDir, err)
				return 1
			}
			dst := filepath.Join(targetDir, filepath.Base(m.Jar))
			if err := copyFile(m.Jar, dst, false); err != nil {
				fmt.Fprintf(os.Stderr, "pdt pick: copy %s -> %s: %v\n", m.Jar, dst, err)
				return 1
			}
		}
		fmt.Printf("copied %d jars into %s\n", len(candidates), rel(filepath.Join(root, "matrix", "mods")))
	}
	return 0
}
