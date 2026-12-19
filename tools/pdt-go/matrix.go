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
	"os"
	"os/exec"
	"path/filepath"
	"regexp"
	"runtime"
	"sort"
	"strings"
	"time"
)

type packResult struct {
	Mods          int               `json:"mods"`
	Booted        bool              `json:"booted"`
	Seconds       float64           `json:"seconds"`
	Discovered    int               `json:"discovered"`
	Loaded        int               `json:"loaded"`
	Failed        int               `json:"failed"`
	Invalid       []string          `json:"invalid_jars,omitempty"`
	Log           string            `json:"log,omitempty"`
	FirstFailures []packFailureItem `json:"first_failures"`
}

type packFailureItem struct {
	Mod    string `json:"mod"`
	Reason string `json:"reason"`
}

var (
	rePuzzleFailure = regexp.MustCompile(`\[Puzzle\]\s+mod\s+(.+?)\s+failed(?:\s+in\s+[^:]+)?:\s+(.+)`)
	reModSummary    = regexp.MustCompile(`\[Puzzle\]\s+mod-summary\s+discovered=(\d+)\s+initialized=(\d+)\s+failed=(\d+)`)
	reLoadedCount   = regexp.MustCompile(`\|\s*(\d+)\s+mod\(s\)`)
)

func cmdMatrix(argv []string) int {
	fs := newFlagSet("matrix")
	client := fs.Bool("client", false, "boot client instead of server")
	timeout := fs.Int("timeout", 600, "timeout seconds")
	noQuarantine := fs.Bool("no-quarantine", false, "ignore matrix/quarantine*.txt")
	loader := fs.String("loader", "mixed", "mixed, all, fabric, neoforge or forge")
	limit := fs.Int("limit", 0, "limit jars per loader (mixed: per source)")
	exclude := fs.String("exclude", "", "comma-separated jar name substrings to exclude")
	modsOverride := fs.String("mods", "", "explicit mods directory (e.g. run-mixed/mods); runs this pack directly")
	gameDirOverride := fs.String("game-dir", "", "reuse an existing game dir (e.g. run-mixed) instead of matrix/packs/<name>/game")
	if err := fs.Parse(argv); err != nil {
		return 2
	}
	if *modsOverride != "" && *loader == "all" {
		fmt.Fprintln(os.Stderr, "pdt matrix: --mods needs a concrete --loader (mixed, fabric, neoforge or forge), not all")
		return 2
	}
	if *modsOverride != "" && !dirExists(func() string {
		p := *modsOverride
		if !filepath.IsAbs(p) {
			p = filepath.Join(root, p)
		}
		return p
	}()) {
		fmt.Fprintf(os.Stderr, "pdt matrix: --mods directory not found: %s\n", *modsOverride)
		return 1
	}
	mode := *loader
	var loaders []string
	switch mode {
	case "mixed":
		loaders = []string{"mixed"}
	case "all":
		loaders = []string{"fabric", "neoforge", "forge"}
	default:
		loaders = []string{mode}
	}

	matrixDir := filepath.Join(root, "matrix")
	results := map[string]packResult{}
	for _, ld := range loaders {
		var jars []struct {
			source string
			path   string
		}
		if *modsOverride != "" {
			dir := *modsOverride
			if !filepath.IsAbs(dir) {
				dir = filepath.Join(root, dir)
			}
			entries, err := os.ReadDir(dir)
			if err != nil {
				fmt.Fprintf(os.Stderr, "pdt matrix: read --mods %s: %v\n", dir, err)
				return 1
			}
			var names []string
			for _, e := range entries {
				if !e.IsDir() && strings.HasSuffix(strings.ToLower(e.Name()), ".jar") {
					names = append(names, e.Name())
				}
			}
			sort.Strings(names)
			if *limit > 0 && len(names) > *limit {
				names = names[:*limit]
			}
			for _, n := range names {
				jars = append(jars, struct {
					source string
					path   string
				}{"", filepath.Join(dir, n)})
			}
		} else if ld == "mixed" {
			for _, src := range []string{"fabric", "neoforge", "forge"} {
				dir := filepath.Join(matrixDir, "mods", src)
				entries, _ := os.ReadDir(dir)
				var names []string
				for _, e := range entries {
					if !e.IsDir() && strings.HasSuffix(strings.ToLower(e.Name()), ".jar") {
						names = append(names, e.Name())
					}
				}
				sort.Strings(names)
				if *limit > 0 && len(names) > *limit {
					names = names[:*limit]
				}
				for _, n := range names {
					jars = append(jars, struct {
						source string
						path   string
					}{src, filepath.Join(dir, n)})
				}
			}
		} else {
			dir := filepath.Join(matrixDir, "mods", ld)
			entries, _ := os.ReadDir(dir)
			var names []string
			for _, e := range entries {
				if !e.IsDir() && strings.HasSuffix(strings.ToLower(e.Name()), ".jar") {
					names = append(names, e.Name())
				}
			}
			sort.Strings(names)
			if *limit > 0 && len(names) > *limit {
				names = names[:*limit]
			}
			for _, n := range names {
				jars = append(jars, struct {
					source string
					path   string
				}{ld, filepath.Join(dir, n)})
			}
		}
		if len(jars) == 0 {
			if ld == "mixed" && *modsOverride == "" {
				fmt.Fprintf(os.Stderr, "pdt matrix: no jars found in %s; pass --mods run-mixed/mods (or populate matrix/mods)\n",
					filepath.Join(matrixDir, "mods"))
			} else {
				fmt.Fprintf(os.Stderr, "pdt matrix: no mod jars selected for %s\n", ld)
			}
			continue
		}
		// Quarantine / exclude filters.
		excludes := splitLowerCSV(*exclude)
		if !*noQuarantine {
			for _, qf := range []string{
				filepath.Join(matrixDir, "quarantine.txt"),
				filepath.Join(matrixDir, map[bool]string{true: "quarantine-client.txt", false: "quarantine-server.txt"}[*client]),
				filepath.Join(matrixDir, "disabled.txt"),
			} {
				if data, err := os.ReadFile(qf); err == nil {
					for _, line := range strings.Split(string(data), "\n") {
						s := strings.TrimSpace(line)
						if s == "" || strings.HasPrefix(s, "#") {
							continue
						}
						excludes = append(excludes, strings.ToLower(s))
					}
				}
			}
		}
		if len(excludes) > 0 {
			filtered := jars[:0]
			for _, j := range jars {
				base := strings.ToLower(filepath.Base(j.path))
				skip := false
				for _, ex := range excludes {
					if strings.Contains(base, ex) {
						skip = true
						break
					}
				}
				if !skip {
					filtered = append(filtered, j)
				}
			}
			jars = filtered
		}
		if len(jars) == 0 {
			fmt.Fprintf(os.Stderr, "pdt matrix: all jars for %s were excluded\n", ld)
			continue
		}
		packName := ld
		if ld == "mixed" {
			packName = "mixed"
		}
		res := runPackTrial(packName, jars, *client, *timeout, *modsOverride, *gameDirOverride)
		results[packName] = res
		fmt.Printf("[pack:%s] booted=%v loaded=%d failed=%d (%.1fs)\n",
			packName, res.Booted, res.Loaded, res.Failed, res.Seconds)
		if res.Log != "" {
			fmt.Printf("   log: %s\n", rel(res.Log))
		}
		for _, inv := range res.Invalid {
			fmt.Printf("   invalid jar: %s\n", inv)
		}
		for i, f := range res.FirstFailures {
			if i >= 5 {
				break
			}
			fmt.Printf("   - %s: %s\n", f.Mod, f.Reason)
		}
	}

	if len(results) == 0 {
		fmt.Fprintln(os.Stderr, "pdt matrix: nothing ran (no mod jars available)")
		return 1
	}
	outName := "pack-server.json"
	if *client {
		outName = "pack-client.json"
	}
	_ = os.MkdirAll(matrixDir, 0o755)
	jb, _ := json.MarshalIndent(results, "", "  ")
	if err := os.WriteFile(filepath.Join(matrixDir, outName), append(jb, '\n'), 0o644); err != nil {
		fmt.Fprintf(os.Stderr, "pdt matrix: write %s: %v\n", outName, err)
		return 1
	}
	allBooted := true
	for _, r := range results {
		if !r.Booted {
			allBooted = false
		}
	}
	if allBooted {
		fmt.Println("hint: run `./pdt issues --dir matrix/packs/mixed` to refresh the issue ledger")
		return 0
	}
	return 1
}

func splitLowerCSV(s string) []string {
	var out []string
	for _, p := range strings.Split(s, ",") {
		if t := strings.ToLower(strings.TrimSpace(p)); t != "" {
			out = append(out, t)
		}
	}
	return out
}

func runPackTrial(packName string, jars []struct {
	source string
	path   string
}, client bool, timeoutSec int, modsOverride, gameDirOverride string) packResult {
	matrixDir := filepath.Join(root, "matrix")
	packDir := filepath.Join(matrixDir, "packs", packName)
	gameDir := filepath.Join(packDir, "game")
	packMods := filepath.Join(packDir, "mods")
	logName := "server.log"
	if client {
		logName = "client.log"
	}
	logPath := filepath.Join(packDir, logName)
	// Validate selected jars early so corrupt downloads show up before launching the game.
	var invalid []string
	valid := jars[:0]
	for _, j := range jars {
		zr, err := zip.OpenReader(j.path)
		if err != nil {
			invalid = append(invalid, fmt.Sprintf("%s: %v", filepath.Base(j.path), err))
			continue
		}
		zr.Close()
		valid = append(valid, j)
	}
	jars = valid
	if len(jars) == 0 {
		return packResult{Mods: 0, Invalid: invalid, Log: logPath}
	}
	if gameDirOverride != "" {
		gameDir = gameDirOverride
		if !filepath.IsAbs(gameDir) {
			gameDir = filepath.Join(root, gameDir)
		}
		_ = os.MkdirAll(packDir, 0o755)
		_ = os.MkdirAll(gameDir, 0o755)
	} else {
		_ = os.MkdirAll(gameDir, 0o755)
		ensureServerProperties(gameDir)
		_ = os.RemoveAll(filepath.Join(gameDir, "world"))
	}
	if modsOverride != "" {
		packMods = modsOverride
		if !filepath.IsAbs(packMods) {
			packMods = filepath.Join(root, packMods)
		}
		_ = os.MkdirAll(packDir, 0o755)
	} else {
		_ = os.RemoveAll(packMods)
		_ = os.MkdirAll(packMods, 0o755)
		for _, j := range jars {
			name := filepath.Base(j.path)
			if packName == "mixed" && j.source != "" {
				name = j.source + "-" + name
			}
			dst := filepath.Join(packMods, name)
			abs, _ := filepath.Abs(j.path)
			if err := os.Symlink(abs, dst); err != nil {
				// Windows without symlink privilege: fall back to copying.
				_ = copyFile(abs, dst, false)
			}
		}
	}
	port := map[string]int{"fabric": 25801, "neoforge": 25802, "forge": 25803, "mixed": 25804}[packName]
	if port == 0 {
		port = 25804
	}
	// Best effort: clear stale listeners on the fixed port.
	killPortListener(port)

	args := []string{
		"--game-dir", gameDir, "--mods", packMods,
		"--accept-eula", "--jvm-args", "-Xmx3G",
	}
	if client {
		args = append(args, "--target", "client")
	} else {
		args = append(args, "--", "--nogui", "--port", fmt.Sprint(port))
	}
	puzzleScript := filepath.Join(root, "puzzle")
	if runtime.GOOS == "windows" {
		if bash, err := exec.LookPath("bash"); err == nil {
			args = append([]string{puzzleScript}, args...)
			puzzleScript = bash
		}
	}
	outFile, err := os.Create(logPath)
	if err != nil {
		fmt.Fprintf(os.Stderr, "pdt matrix: create log %s: %v\n", logPath, err)
		return packResult{Mods: len(jars), Invalid: invalid, Log: logPath}
	}
	defer outFile.Close()
	cmd := exec.Command(puzzleScript, args...)
	cmd.Dir = root
	cmd.Stdout = outFile
	cmd.Stderr = outFile
	cmd.Env = append(os.Environ(), "PUZZLE_DEV=1")
	setDetached(cmd)
	fmt.Printf("[pack:%s] starting %d mods ...\n", packName, len(jars))
	start := time.Now()
	if err := cmd.Start(); err != nil {
		fmt.Fprintf(os.Stderr, "pdt matrix: start: %v\n", err)
		return packResult{Mods: len(jars), Seconds: round1(time.Since(start).Seconds()), Invalid: invalid, Log: logPath}
	}
	waitCh := make(chan error, 1)
	go func() { waitCh <- cmd.Wait() }()
	marker := "Done ("
	if client {
		marker = "[Puzzle] client-ready"
	}
	ok := false
	exited := false
	deadline := time.Now().Add(time.Duration(timeoutSec) * time.Second)
	for time.Now().Before(deadline) {
		if data, err := os.ReadFile(logPath); err == nil {
			text := string(data)
			if strings.Contains(text, marker) {
				if !client || (strings.Contains(text, marker) && strings.Contains(text, "Puzzle 0.1.0 |")) {
					if client {
						time.Sleep(4 * time.Second)
						select {
						case <-waitCh:
							exited = true
						default:
							ok = true
						}
					} else {
						ok = true
					}
					break
				}
			}
		}
		select {
		case <-waitCh:
			exited = true
		case <-time.After(time.Second):
		}
		if exited {
			break
		}
	}
	killTree(cmd, false)
	select {
	case <-waitCh:
	case <-time.After(20 * time.Second):
		killTree(cmd, true)
		select {
		case <-waitCh:
		case <-time.After(5 * time.Second):
		}
	}
	seconds := round1(time.Since(start).Seconds())
	text := ""
	if data, err := os.ReadFile(logPath); err == nil {
		text = string(data)
	}
	discovered, loaded, summaryFailed := 0, 0, 0
	if m := reModSummary.FindStringSubmatch(text); m != nil {
		fmt.Sscanf(m[1], "%d", &discovered)
		fmt.Sscanf(m[2], "%d", &loaded)
		fmt.Sscanf(m[3], "%d", &summaryFailed)
	} else if m := reLoadedCount.FindStringSubmatch(text); m != nil {
		fmt.Sscanf(m[1], "%d", &discovered)
	}
	var failures []packFailureItem
	seenFailed := map[string]bool{}
	for _, m := range rePuzzleFailure.FindAllStringSubmatch(text, -1) {
		if seenFailed[m[1]] {
			continue
		}
		seenFailed[m[1]] = true
		reason := m[2]
		if len(reason) > 160 {
			reason = reason[:160]
		}
		failures = append(failures, packFailureItem{Mod: m[1], Reason: reason})
	}
	if strings.Contains(text, "without triggering mod initialisation") {
		failures = append(failures, packFailureItem{Mod: "(bootstrap)", Reason: "mod initialisation hook never fired"})
	}
	failed := len(failures)
	if summaryFailed > failed {
		failed = summaryFailed
	}
	if discovered > 0 && summaryFailed == 0 {
		loaded = discovered - len(seenFailed)
		if loaded < 0 {
			loaded = 0
		}
	}
	first := failures
	if len(first) > 8 {
		first = first[:8]
	}
	if first == nil {
		first = []packFailureItem{}
	}
	return packResult{
		Mods: len(jars), Booted: ok, Seconds: seconds, Discovered: discovered,
		Loaded: loaded, Failed: failed, Invalid: invalid, Log: logPath,
		FirstFailures: first,
	}
}

func ensureServerProperties(dir string) {
	propsPath := filepath.Join(dir, "server.properties")
	data, _ := os.ReadFile(propsPath)
	existing := string(data)
	lines := strings.Split(strings.ReplaceAll(existing, "\r\n", "\n"), "\n")
	desired := []string{
		"online-mode=false", "level-type=minecraft:flat", "generate-structures=false",
		"spawn-protection=0", "difficulty=peaceful", "enforce-secure-profile=false",
	}
	for _, kv := range desired {
		key := kv
		if idx := strings.Index(kv, "="); idx >= 0 {
			key = kv[:idx]
		}
		found := false
		for i, l := range lines {
			if strings.HasPrefix(l, key+"=") {
				lines[i] = kv
				found = true
			}
		}
		if !found {
			lines = append(lines, kv)
		}
	}
	_ = os.WriteFile(propsPath, []byte(strings.Join(lines, "\n")+"\n"), 0o644)
}

func waitWithTimeout(cmd *exec.Cmd, d time.Duration) {
	done := make(chan struct{})
	go func() {
		_ = cmd.Wait()
		close(done)
	}()
	select {
	case <-done:
	case <-time.After(d):
	}
}

func round1(v float64) float64 {
	return float64(int64(v*10+0.5)) / 10
}
