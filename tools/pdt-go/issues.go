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
	"encoding/json"
	"fmt"
	"io"
	"os"
	"path/filepath"
	"regexp"
	"runtime"
	"sort"
	"strconv"
	"strings"
	"sync"
	"time"
)

type Issue struct {
	Level     string   `json:"level"`
	Category  string   `json:"category"`
	Side      string   `json:"side"`
	Mod       string   `json:"mod,omitempty"`
	Message   string   `json:"message"`
	Count     int      `json:"count"`
	Samples   []string `json:"samples,omitempty"`
	Detail    string   `json:"detail,omitempty"`
	Files     []string `json:"files,omitempty"`
	FirstSeen string   `json:"first_seen,omitempty"`
}

type issueKey struct {
	level, category, side, mod, message string
}

type IssueReport struct {
	GeneratedAt string         `json:"generated_at"`
	Logs        []string       `json:"logs"`
	ReadErrors  []string       `json:"read_errors,omitempty"`
	TotalLines  int            `json:"total_lines"`
	Counts      map[string]int `json:"counts"`
	Issues      []Issue        `json:"issues"`
}

var (
	reTimestamp  = regexp.MustCompile(`^\[?\d{1,2}:\d{2}:\d{2}(?:\.\d+)?\]?\s*`)
	reLogLevel   = regexp.MustCompile(`\b(TRACE|DEBUG|INFO|WARN|ERROR|FATAL)\b`)
	reModFail    = regexp.MustCompile(`\[Puzzle\]\s+mod\s+(\S+)\s+failed(?:\s+in\s+[^:]+)?:\s*(.*)`)
	reModFailAlt = regexp.MustCompile(`mod\s+(\S+)\s+failed\s+in\s+[^:]+:\s*(.*)`)
	reEnumFail   = regexp.MustCompile(`enum extension failed:\s*"([^"]+)"\s*->\s*(.*)`)
	reDataFixer  = regexp.MustCompile(`No data fixer registered for\s+(\S+)`)
	reDone       = regexp.MustCompile(`Done \(([0-9.]+)s\)`)
	reLoadTook   = regexp.MustCompile(`Dedicated server took ([0-9.]+) seconds to load`)
	reCause      = regexp.MustCompile(`Caused by:\s*(.+)`)
	reDigits     = regexp.MustCompile(`\d+`)
	reSpaces     = regexp.MustCompile(`\s+`)
	reBlockstate = regexp.MustCompile(`Exception loading blockstate definition: '([^']+)'(.*)`)
	reMissingTex = regexp.MustCompile(`Missing textures in model ([^#\s:]+):([^#\s]+)#?([^\s:]*)`)
	reShaderID   = regexp.MustCompile(`(?i)(?:shader|program)\s+['"]?([a-z0-9_.-]+:[a-z0-9_./-]+)`)
	reNamespace  = regexp.MustCompile(`\b([a-z0-9_.-]+):[a-z0-9_./-]+`)
	reParticle   = regexp.MustCompile(`Missing particle sprites:\s*([a-z0-9_.-]+):`)
	reModelLoad  = regexp.MustCompile(`Unable to load model:\s*'([^']+)'`)
	reJavacLine  = regexp.MustCompile(`(?m)^(.+?\.java):(\d+):\s*(error|warning):\s*(.+)$`)
	reGoLine     = regexp.MustCompile(`(?m)^(.+?\.go):(\d+)(?::(\d+))?:\s*(.+)$`)
	reBashLine   = regexp.MustCompile(`(?m)^(.+?):\s*line\s+(\d+):\s*(.+)$`)
	rePyFile     = regexp.MustCompile(`^File "([^"]+)", line (\d+), in (.+)$`)
	reJavaExc    = regexp.MustCompile(`\b((?:[A-Za-z_$][\w$]*\.)+[A-Z][\w$]*(?:Exception|Error|Throwable))\b(?::\s*(.*))?`)
	reStubHit    = regexp.MustCompile(`\[Puzzle\]\s+stub\s+hit:\s+mod=(\S+)\s+stub=(\S+)`)
)

type logKind int

const (
	kindGeneric logKind = iota
	kindMinecraft
	kindCrash
	kindBuild
	kindPython
	kindJava
)

func detectLogKind(path, content string) logKind {
	base := strings.ToLower(filepath.Base(path))
	if strings.Contains(content, "---- Minecraft Crash Report ----") ||
		(strings.Contains(content, "Description:") && strings.Contains(content, "Time:") && strings.Contains(content, "-- System Details --")) {
		return kindCrash
	}
	if strings.HasSuffix(base, ".py") || strings.Contains(content, "Traceback (most recent call last):") {
		return kindPython
	}
	if strings.Contains(content, "javac") && strings.Contains(content, ".java:") ||
		reJavacLine.MatchString(content) || reGoLine.MatchString(content) {
		return kindBuild
	}
	if strings.Contains(content, "[Puzzle]") || strings.Contains(content, "Render thread") ||
		strings.Contains(content, "Dedicated server") || strings.Contains(content, "net.minecraft.") ||
		strings.Contains(content, "target=CLIENT") || strings.Contains(content, "target=SERVER") {
		return kindMinecraft
	}
	for _, line := range strings.Split(content, "\n") {
		if strings.HasPrefix(strings.TrimSpace(line), "at ") && strings.Contains(line, "(") {
			return kindJava
		}
	}
	return kindGeneric
}

// knownNamespace reports whether a resource namespace is a loader/vanilla scope rather than a mod id.
func modFromNamespace(ns string) string {
	ns = strings.ToLower(strings.TrimSpace(ns))
	switch ns {
	case "", "minecraft", "neoforge", "forge", "fabric", "fabricloader", "puzzle", "java", "jdk", "gl",
		"http", "https", "file", "jar", "class", "sun", "javax":
		return ""
	}
	return ns
}

// inferMod extracts the most likely mod id from a log line or message.
func inferMod(line string) string {
	if m := reModFail.FindStringSubmatch(line); m != nil {
		return m[1]
	}
	if m := reModFailAlt.FindStringSubmatch(line); m != nil {
		return m[1]
	}
	if m := reShaderID.FindStringSubmatch(line); m != nil {
		return modFromNamespace(strings.SplitN(m[1], ":", 2)[0])
	}
	if m := reBlockstate.FindStringSubmatch(line); m != nil {
		if idx := strings.Index(m[1], ":"); idx > 0 {
			return modFromNamespace(m[1][:idx])
		}
	}
	if m := reMissingTex.FindStringSubmatch(line); m != nil {
		return modFromNamespace(m[1])
	}
	if m := reParticle.FindStringSubmatch(line); m != nil {
		return modFromNamespace(m[1])
	}
	if m := reModelLoad.FindStringSubmatch(line); m != nil {
		if idx := strings.Index(m[1], ":"); idx > 0 {
			return modFromNamespace(m[1][:idx])
		}
	}
	// Prefer namespaced ids that appear in quotes or after common markers, so timestamps and URLs
	// do not get mistaken for mod ids.
	for _, marker := range []string{"'", "\"", "for ", "model ", "shader ", "blockstate ", "texture ", "resource "} {
		idx := strings.Index(line, marker)
		if idx < 0 {
			continue
		}
		rest := line[idx+len(marker):]
		if m := reNamespace.FindStringSubmatch(rest); m != nil {
			if mod := modFromNamespace(m[1]); mod != "" {
				return mod
			}
		}
	}
	return ""
}

func levelOf(line string) string {
	if m := reLogLevel.FindStringSubmatch(line); m != nil {
		return m[1]
	}
	up := strings.ToUpper(line)
	switch {
	case strings.Contains(up, "ERROR"):
		return "ERROR"
	case strings.Contains(up, "WARN"):
		return "WARN"
	}
	return ""
}

func stripPrefix(line string) string {
	s := strings.TrimSpace(line)
	// common format: [16:13:24] [main/ERROR]: text
	if strings.HasPrefix(s, "[") {
		if idx := strings.Index(s, "]: "); idx >= 0 && idx < 70 {
			s = strings.TrimSpace(s[idx+3:])
		}
	}
	s = reTimestamp.ReplaceAllString(s, "")
	return strings.TrimSpace(s)
}

func normalizeMsg(s string) string {
	s = strings.TrimSpace(s)
	s = reSpaces.ReplaceAllString(s, " ")
	if len(s) > 300 {
		s = s[:300]
	}
	return s
}

type analyzer struct {
	entries map[issueKey]*Issue
	order   []issueKey
}

func newAnalyzer() *analyzer {
	return &analyzer{entries: map[issueKey]*Issue{}}
}

func (a *analyzer) add(key issueKey, sample, file string, lineNo int) {
	a.addDetail(key, sample, "", file, lineNo)
}

func (a *analyzer) addDetail(key issueKey, sample, detail, file string, lineNo int) {
	it, ok := a.entries[key]
	if !ok {
		it = &Issue{Level: key.level, Category: key.category, Side: key.side, Mod: key.mod,
			Message: key.message}
		a.entries[key] = it
		a.order = append(a.order, key)
	}
	it.Count++
	if it.Detail == "" && detail != "" {
		it.Detail = normalizeMsg(detail)
	}
	if sample != "" && len(it.Samples) < 4 {
		dup := false
		for _, x := range it.Samples {
			if x == sample {
				dup = true
				break
			}
		}
		if !dup {
			it.Samples = append(it.Samples, sample)
		}
	}
	if file != "" {
		found := false
		for _, x := range it.Files {
			if x == file {
				found = true
				break
			}
		}
		if !found && len(it.Files) < 6 {
			it.Files = append(it.Files, file)
		}
	}
	if it.FirstSeen == "" {
		it.FirstSeen = fmt.Sprintf("%s:%d", file, lineNo)
	}
}

// merge folds per-file analyzer results into a in log order so FirstSeen and samples stay deterministic.
func (a *analyzer) merge(o *analyzer) {
	if o == nil {
		return
	}
	for _, k := range o.order {
		src := o.entries[k]
		it, ok := a.entries[k]
		if !ok {
			cp := *src
			cp.Samples = append([]string(nil), src.Samples...)
			cp.Files = append([]string(nil), src.Files...)
			a.entries[k] = &cp
			a.order = append(a.order, k)
			continue
		}
		it.Count += src.Count
		if it.Detail == "" {
			it.Detail = src.Detail
		}
		for _, s := range src.Samples {
			if len(it.Samples) >= 4 {
				break
			}
			dup := false
			for _, x := range it.Samples {
				if x == s {
					dup = true
					break
				}
			}
			if !dup {
				it.Samples = append(it.Samples, s)
			}
		}
		for _, f := range src.Files {
			if len(it.Files) >= 6 {
				break
			}
			dup := false
			for _, x := range it.Files {
				if x == f {
					dup = true
					break
				}
			}
			if !dup {
				it.Files = append(it.Files, f)
			}
		}
		if it.FirstSeen == "" {
			it.FirstSeen = src.FirstSeen
		}
	}
}

func splitLogLines(data []byte) []string {
	s := strings.ReplaceAll(string(data), "\r\n", "\n")
	return strings.Split(s, "\n")
}

func inferSide(path, content string) string {
	base := strings.ToLower(filepath.Base(path))
	if strings.Contains(base, "client") {
		return "client"
	}
	if strings.Contains(base, "server") {
		return "server"
	}
	if strings.Contains(content, "target=CLIENT") || strings.Contains(content, "Render thread") ||
		strings.Contains(content, "Sound engine started") || strings.Contains(content, "GLFW") {
		return "client"
	}
	if strings.Contains(content, "target=SERVER") || strings.Contains(content, "Dedicated server") {
		return "server"
	}
	return "server"
}

func cmdIssues(argv []string) int {
	fs := newFlagSet("issues")
	var logs multiFlag
	var dirs multiFlag
	fs.Var(&logs, "log", "log file to analyze (repeatable)")
	fs.Var(&dirs, "dir", "run directory (reads logs/latest.log) or log directory (repeatable)")
	minLevel := fs.String("min", "P2", "minimum level to report: P0, P1, P2")
	failOn := fs.String("fail-on", "none", "return non-zero when this level or higher has issues: P0, P1, P2, none")
	outDir := fs.String("out", filepath.Join(root, "matrix"), "output directory for issues.json/issues.md")
	quiet := fs.Bool("quiet", false, "only print summary")
	asJSON := fs.Bool("json", false, "print JSON report to stdout")
	asMD := fs.Bool("md", false, "print Markdown report to stdout (default)")
	noWrite := fs.Bool("no-write", false, "do not write issues.json/issues.md")
	if err := fs.Parse(argv); err != nil {
		return 2
	}

	files, err := resolveLogFiles(logs, dirs)
	if err != nil {
		fmt.Fprintf(os.Stderr, "pdt issues: %v\n", err)
		return 1
	}
	if len(files) == 0 {
		fmt.Fprintln(os.Stderr, "pdt issues: no log files found (use --log FILE or --dir DIR)")
		return 1
	}
	minRank := levelRank(*minLevel)
	if minRank < 0 {
		fmt.Fprintf(os.Stderr, "pdt issues: invalid --min %q (use P0/P1/P2)\n", *minLevel)
		return 2
	}
	failRank := -1
	if strings.ToLower(strings.TrimSpace(*failOn)) != "none" {
		failRank = levelRank(*failOn)
		if failRank < 0 {
			fmt.Fprintf(os.Stderr, "pdt issues: invalid --fail-on %q (use P0/P1/P2/none)\n", *failOn)
			return 2
		}
	}

	rep := IssueReport{GeneratedAt: time.Now().Format(time.RFC3339), Counts: map[string]int{"P0": 0, "P1": 0, "P2": 0}}

	// Read stdin once up front (cannot be read from multiple workers).
	var stdinData []byte
	var stdinErr error
	for _, f := range files {
		if f == "-" {
			stdinData, stdinErr = io.ReadAll(os.Stdin)
			break
		}
	}

	type fileResult struct {
		display  string
		readErr  error
		lines    int
		analyzer *analyzer
	}
	results := make([]*fileResult, len(files))
	workers := runtime.NumCPU()
	if workers < 2 {
		workers = 2
	}
	if workers > len(files) {
		workers = len(files)
	}
	jobs := make(chan int)
	var wg sync.WaitGroup
	for w := 0; w < workers; w++ {
		wg.Add(1)
		go func() {
			defer wg.Done()
			for idx := range jobs {
				file := files[idx]
				r := &fileResult{display: file, analyzer: newAnalyzer()}
				var data []byte
				var err error
				label := file
				if file == "-" {
					data, err = stdinData, stdinErr
					label = "stdin.log"
					r.display = "<stdin>"
				} else {
					abs, _ := filepath.Abs(file)
					r.display = rel(abs)
					data, err = os.ReadFile(file)
				}
				if err != nil {
					r.readErr = err
					results[idx] = r
					continue
				}
				lines := splitLogLines(data)
				r.lines = len(lines)
				side := inferSide(label, string(data))
				kind := detectLogKind(label, string(data))
				if kind == kindCrash {
					analyzeCrash(r.analyzer, lines, file, side)
				} else {
					analyzeLines(r.analyzer, lines, file, side, kind)
				}
				results[idx] = r
			}
		}()
	}
	for i := range files {
		jobs <- i
	}
	close(jobs)
	wg.Wait()

	a := newAnalyzer()
	stdinSeen := false
	for i, r := range results {
		file := files[i]
		if r == nil {
			continue
		}
		if file == "-" && stdinSeen {
			continue
		}
		if file == "-" {
			stdinSeen = true
		}
		rep.Logs = append(rep.Logs, r.display)
		if r.readErr != nil {
			fmt.Fprintf(os.Stderr, "pdt issues: read %s: %v\n", r.display, r.readErr)
			rep.ReadErrors = append(rep.ReadErrors, fmt.Sprintf("%s: %v", r.display, r.readErr))
			continue
		}
		rep.TotalLines += r.lines
		a.merge(r.analyzer)
	}

	gateCounts := map[string]int{"P0": 0, "P1": 0, "P2": 0}
	for _, k := range a.order {
		it := a.entries[k]
		if _, ok := gateCounts[it.Level]; ok {
			gateCounts[it.Level] += it.Count
		}
	}
	issues := make([]Issue, 0, len(a.order))
	for _, k := range a.order {
		it := a.entries[k]
		rank := levelRank(it.Level)
		if rank > minRank {
			continue
		}
		issues = append(issues, *it)
	}
	sort.SliceStable(issues, func(i, j int) bool {
		ri, rj := levelRank(issues[i].Level), levelRank(issues[j].Level)
		if ri != rj {
			return ri < rj
		}
		if issues[i].Count != issues[j].Count {
			return issues[i].Count > issues[j].Count
		}
		return issues[i].Message < issues[j].Message
	})
	for _, it := range issues {
		if _, ok := rep.Counts[it.Level]; ok {
			rep.Counts[it.Level] += it.Count
		}
	}
	rep.Issues = issues

	if !*noWrite {
		if err := os.MkdirAll(*outDir, 0o755); err != nil {
			fmt.Fprintf(os.Stderr, "pdt issues: mkdir %s: %v\n", *outDir, err)
			return 1
		}
		jb, _ := json.MarshalIndent(rep, "", "  ")
		if err := os.WriteFile(filepath.Join(*outDir, "issues.json"), append(jb, '\n'), 0o644); err != nil {
			fmt.Fprintf(os.Stderr, "pdt issues: write json: %v\n", err)
			return 1
		}
		if err := os.WriteFile(filepath.Join(*outDir, "issues.md"), []byte(renderIssueMarkdown(rep)), 0o644); err != nil {
			fmt.Fprintf(os.Stderr, "pdt issues: write md: %v\n", err)
			return 1
		}
	}

	if *quiet {
		fmt.Printf("P0=%d P1=%d P2=%d (issues=%d, logs=%d)\n",
			rep.Counts["P0"], rep.Counts["P1"], rep.Counts["P2"], len(rep.Issues), len(rep.Logs))
	} else if *asJSON {
		jb, _ := json.MarshalIndent(rep, "", "  ")
		fmt.Println(string(jb))
	} else if *asMD || !*asJSON {
		fmt.Print(renderIssueMarkdown(rep))
	}
	if failRank >= 0 {
		for _, lvl := range []string{"P0", "P1", "P2"} {
			if levelRank(lvl) <= failRank && gateCounts[lvl] > 0 {
				return 1
			}
		}
	}
	if len(rep.ReadErrors) > 0 {
		return 1
	}
	return 0
}

func levelRank(level string) int {
	switch strings.ToUpper(strings.TrimSpace(level)) {
	case "P0":
		return 0
	case "P1":
		return 1
	case "P2":
		return 2
	default:
		return -1
	}
}

func resolveLogFiles(logs, dirs []string) ([]string, error) {
	seen := map[string]bool{}
	var out []string
	add := func(p string) {
		if p == "-" {
			if !seen["-"] {
				seen["-"] = true
				out = append(out, "-")
			}
			return
		}
		if !filepath.IsAbs(p) && !fileExists(p) && fileExists(filepath.Join(root, p)) {
			p = filepath.Join(root, p)
		}
		abs, err := filepath.Abs(p)
		if err != nil {
			abs = p
		}
		if seen[abs] {
			return
		}
		if st, err := os.Stat(abs); err == nil && !st.IsDir() {
			seen[abs] = true
			out = append(out, abs)
		}
	}
	for _, l := range logs {
		if l == "-" {
			add("-")
			continue
		}
		matches, _ := filepath.Glob(l)
		if len(matches) == 0 {
			if !fileExists(l) && fileExists(filepath.Join(root, l)) {
				l = filepath.Join(root, l)
			}
			if !fileExists(l) {
				return nil, fmt.Errorf("log file not found: %s", l)
			}
			add(l)
		} else {
			for _, m := range matches {
				add(m)
			}
		}
	}
	for _, d := range dirs {
		p := d
		if !filepath.IsAbs(p) {
			p = filepath.Join(root, p)
		}
		if !dirExists(p) {
			return nil, fmt.Errorf("log directory not found: %s", p)
		}
		before := len(out)
		// run dir layout: <dir>/logs/latest.log; arbitrary log dirs: *.log + crash reports.
		hasLatest := false
		for _, name := range []string{
			filepath.Join("logs", "latest.log"),
			"server.log", "client.log", "latest.log",
		} {
			if fileExists(filepath.Join(p, name)) {
				add(filepath.Join(p, name))
				if strings.HasSuffix(name, "latest.log") {
					hasLatest = true
				}
			}
		}
		patterns := []string{
			"*.log", filepath.Join("crash-reports", "*.txt"), "hs_err_pid*.log",
		}
		if !hasLatest {
			patterns = append(patterns, filepath.Join("logs", "*.log"))
		}
		for _, pat := range patterns {
			ms, _ := filepath.Glob(filepath.Join(p, pat))
			sort.Strings(ms)
			for _, m := range ms {
				add(m)
			}
		}
		if len(out) == before {
			return nil, fmt.Errorf("no log files found in directory: %s (looked for logs/latest.log, server.log, client.log, latest.log, *.log, logs/*.log, crash-reports/*.txt)", p)
		}
	}
	if len(logs) == 0 && len(dirs) == 0 {
		patterns := []string{
			filepath.Join(root, "matrix", "packs", "*", "server.log"),
			filepath.Join(root, "matrix", "packs", "*", "client.log"),
			filepath.Join(root, "matrix", "packs", "*", "crash-reports", "*.txt"),
			filepath.Join(root, "run-*", "logs", "latest.log"),
			filepath.Join(root, "run-*", "crash-reports", "*.txt"),
			filepath.Join(root, "logs", "latest.log"),
			filepath.Join(root, "build", "*.log"),
		}
		var found []string
		for _, pat := range patterns {
			ms, _ := filepath.Glob(pat)
			found = append(found, ms...)
		}
		sort.Slice(found, func(i, j int) bool {
			si, _ := os.Stat(found[i])
			sj, _ := os.Stat(found[j])
			if si == nil || sj == nil {
				return found[i] < found[j]
			}
			return si.ModTime().After(sj.ModTime())
		})
		for _, p := range found {
			add(p)
		}
	}
	return out, nil
}

func analyzeCrash(a *analyzer, lines []string, file, side string) {
	desc := ""
	exc := ""
	frame := ""
	for i, raw := range lines {
		t := strings.TrimSpace(raw)
		if strings.HasPrefix(t, "-- System Details --") && (desc != "" || exc != "") {
			_ = i
			break
		}
		if strings.HasPrefix(t, "Description:") && desc == "" {
			desc = strings.TrimSpace(strings.TrimPrefix(t, "Description:"))
			continue
		}
		if exc == "" && !strings.HasPrefix(t, "at ") && !strings.HasPrefix(t, "Caused by:") {
			if m := reJavaExc.FindStringSubmatch(t); m != nil {
				exc = m[1]
				if strings.TrimSpace(m[2]) != "" {
					exc += ": " + normalizeMsg(strings.TrimSpace(m[2]))
				}
			}
		}
		if frame == "" && strings.HasPrefix(t, "at ") {
			frame = t
		}
	}
	msg := "Minecraft crash"
	if desc != "" {
		msg += ": " + desc
	}
	if exc != "" {
		msg += " -> " + exc
	}
	detail := frame
	if detail == "" {
		detail = "no stack frame parsed; inspect crash report"
	}
	sample := "crash report: " + desc
	if exc != "" {
		sample += " | " + exc
	}
	a.addDetail(issueKey{"P0", "CrashReport", side, "", normalizeMsg(msg)}, sample, detail, file, 1)
	for i, raw := range lines {
		t := strings.TrimSpace(raw)
		if strings.Contains(t, "Mixin apply failed") || strings.Contains(t, "MixinApplyError") {
			d := lookAheadFrame(lines, i, 8)
			a.addDetail(issueKey{"P1", "MixinError", side, "", normalizeMsg(stripPrefix(t))},
				normalizeMsg(t), d, file, i+1)
		}
	}
}

func compileDetail(lines []string, idx int) string {
	var parts []string
	for j := idx + 1; j < len(lines) && j <= idx+4; j++ {
		t := strings.TrimSpace(lines[j])
		if t == "" {
			continue
		}
		if reJavacLine.MatchString(t) || reGoLine.MatchString(t) {
			break
		}
		parts = append(parts, t)
		if len(parts) >= 3 {
			break
		}
	}
	joined := strings.Join(parts, " / ")
	if len(joined) > 300 {
		joined = joined[:300]
	}
	return joined
}

func lookAheadFrame(lines []string, idx, max int) string {
	end := idx + max
	if end > len(lines) {
		end = len(lines)
	}
	for i := idx + 1; i < end; i++ {
		t := strings.TrimSpace(lines[i])
		if strings.HasPrefix(t, "at ") {
			return t
		}
		if strings.HasPrefix(t, "Caused by:") {
			return t
		}
	}
	return ""
}

// interestingKeywords lists substrings that can trigger any rule in analyzeLines. Lines without any of
// them (most INFO chatter) skip the full rule chain.
var interestingKeywords = []string{
	"error", "warn", "fatal", "fail", "missing", "exception", "traceback", "can't keep up",
	"done (", "dedicated server took", "couldn't", "unknown", "parse error", "unable to load",
	"not all defined tags", "warning:", ".java:", ".go:", ": line ", "crash", "verifyerror",
	"illegalaccesserror", "abstractmethoderror", "incompatibleclasschange", "outofmemory",
	"stackoverflow", "sprite", "resource location", "deprecat", "duplicate", "stub hit",
}

func interestingLine(lower string) bool {
	for _, k := range interestingKeywords {
		if strings.Contains(lower, k) {
			return true
		}
	}
	return false
}

// isLinkageLine reports whether line carries a JVM linkage/class-loading failure root cause.
func isLinkageLine(line string) bool {
	for _, marker := range []string{
		"NoClassDefFoundError", "NoSuchMethodError", "NoSuchFieldError", "LinkageError",
		"UnsupportedClassVersionError", "VerifyError", "IllegalAccessError", "AbstractMethodError",
		"IncompatibleClassChangeError", "ClassNotFoundException",
	} {
		if strings.Contains(line, marker) {
			return true
		}
	}
	return false
}

func analyzeLines(a *analyzer, lines []string, file, side string, kind logKind) {
	if kind == kindBuild {
		side = "build"
	} else if kind == kindPython {
		side = "tool"
	}
	for i := 0; i < len(lines); i++ {
		raw := lines[i]
		line := strings.TrimSpace(raw)
		if line == "" {
			continue
		}
		lower := strings.ToLower(line)
		if !interestingLine(lower) {
			continue
		}
		clean := stripPrefix(line)
		lvl := levelOf(line)

		// Python traceback: aggregate the whole block with its last frame and exception line.
		if strings.Contains(line, "Traceback (most recent call last):") {
			lastFrame := ""
			final := ""
			end := i + 1
			for ; end < len(lines); end++ {
				s := lines[end]
				t := strings.TrimSpace(s)
				if t == "" {
					break
				}
				if fm := rePyFile.FindStringSubmatch(t); fm != nil {
					lastFrame = fmt.Sprintf("at File %q, line %s, in %s", fm[1], fm[2], fm[3])
					continue
				}
				if strings.HasPrefix(s, " ") || strings.HasPrefix(s, "\t") {
					continue
				}
				final = t
				break
			}
			if final == "" {
				final = "Traceback (most recent call last)"
			}
			detail := lastFrame
			if detail == "" && end > i+1 {
				for j := end - 1; j > i; j-- {
					if t := strings.TrimSpace(lines[j]); t != "" {
						detail = t
						break
					}
				}
			}
			a.addDetail(issueKey{"P1", "PythonTraceback", side, "", normalizeMsg(final)},
				final, detail, file, i+1)
			i = end
			continue
		}
		// javac diagnostics: keep file:line in the key so every compile error stays located.
		if m := reJavacLine.FindStringSubmatch(line); m != nil {
			if m[3] == "error" {
				loc := m[1] + ":" + m[2]
				msg := normalizeMsg(m[4])
				a.addDetail(issueKey{"P0", "CompileError", side, "", loc + ": " + msg},
					clean, compileDetail(lines, i), file, i+1)
			}
			continue
		}
		// Go compiler / vet diagnostics.
		if m := reGoLine.FindStringSubmatch(line); m != nil {
			loc := m[1] + ":" + m[2]
			if m[3] != "" {
				loc += ":" + m[3]
			}
			msg := normalizeMsg(m[4])
			a.addDetail(issueKey{"P0", "GoCompileError", side, "", loc + ": " + msg},
				clean, compileDetail(lines, i), file, i+1)
			continue
		}
		// Shell script failures with file:line context.
		if m := reBashLine.FindStringSubmatch(line); m != nil {
			ml := strings.ToLower(m[3])
			if strings.Contains(ml, "command not found") || strings.Contains(ml, "no such file") ||
				strings.Contains(ml, "syntax error") || strings.Contains(ml, "unbound variable") ||
				strings.Contains(ml, "permission denied") || strings.Contains(ml, "cannot execute") {
				loc := m[1] + ": line " + m[2]
				a.addDetail(issueKey{"P1", "ShellError", side, "", loc + ": " + normalizeMsg(m[3])},
					clean, loc, file, i+1)
				continue
			}
		}

		// P0: loader resolution / mod loading failures (Fabric, NeoForge, Forge).
		if strings.Contains(lower, "mod resolution") || strings.Contains(lower, "incompatible mod set") ||
			strings.Contains(lower, "could not find required mod") || strings.Contains(lower, "failed to create mod file") ||
			strings.Contains(lower, "failed to load mod file") || strings.Contains(lower, "modloadingexception") ||
			strings.Contains(lower, "loadingfailedexception") || strings.Contains(lower, "missing or unsupported mandatory dependencies") ||
			strings.Contains(lower, "mod file is invalid") || strings.Contains(lower, "failed to load mod") {
			detail := lookAheadCause(lines, i, 20)
			if detail == "" {
				detail = lookAheadFrame(lines, i, 12)
			}
			a.addDetail(issueKey{"P0", "LoaderDependency", side, inferMod(line), normalizeMsg(clean)},
				clean, detail, file, i+1)
			continue
		}
		// P2: mixin optional-target probes (the target class legitimately does not exist in this pack).
		if strings.Contains(line, "[mixin/WARN]") &&
			(strings.Contains(lower, "error loading class:") || strings.Contains(lower, "catching java.lang.") ||
				strings.Contains(lower, "classnotfoundexception")) {
			a.add(issueKey{"P2", "MixinProbe", side, "", "optional mixin target class not present"}, clean, file, i+1)
			continue
		}
		// P2: generated shape stub was invoked (shape present, behavior not wired; LONGTAIL_PLAN §2.2).
		if m := reStubHit.FindStringSubmatch(line); m != nil {
			mod := m[1]
			if mod == "unknown" {
				mod = ""
			}
			a.addDetail(issueKey{"P2", "StubHit", side, mod, "shape stub invoked: " + m[2]},
				clean, "", file, i+1)
			continue
		}
		// P1: Mixin apply / injection failures in regular logs (crash reports are handled separately).
		if !isLinkageLine(line) && (strings.Contains(lower, "mixin apply failed") || strings.Contains(lower, "mixinapplyerror") ||
			strings.Contains(lower, "invalidinjectionexception") || strings.Contains(lower, "invalidmixinexception") ||
			strings.Contains(lower, "injection error") ||
			(strings.Contains(lower, "mixin") && strings.Contains(lower, "failed"))) {
			detail := lookAheadFrame(lines, i, 15)
			if detail == "" {
				detail = lookAheadCause(lines, i, 15)
			}
			a.addDetail(issueKey{"P1", "MixinError", side, inferMod(line), normalizeMsg(clean)},
				clean, detail, file, i+1)
			continue
		}
		// P0: JVM-level fatal errors.
		if strings.Contains(lower, "outofmemoryerror") || strings.Contains(lower, "stackoverflowerror") {
			a.addDetail(issueKey{"P0", "JvmError", side, inferMod(line), normalizeMsg(clean)},
				clean, lookAheadFrame(lines, i, 15), file, i+1)
			continue
		}

		// P0: mod initialisation failures
		if m := reModFail.FindStringSubmatch(line); m != nil {
			msg := strings.TrimSpace(m[2])
			if msg == "" {
				msg = "mod initialisation failed"
			}
			a.add(issueKey{"P0", "ModInitFailed", side, m[1], normalizeMsg(msg)}, clean, file, i+1)
			continue
		}
		if m := reModFailAlt.FindStringSubmatch(line); m != nil && strings.Contains(line, "failed in") {
			a.add(issueKey{"P0", "ModInitFailed", side, m[1], normalizeMsg(m[2])}, clean, file, i+1)
			continue
		}
		// P0: enum extension failures
		if m := reEnumFail.FindStringSubmatch(line); m != nil {
			msg := fmt.Sprintf("enum extension %q -> %s", m[1], strings.TrimSpace(m[2]))
			a.add(issueKey{"P0", "EnumExtensionFailed", side, "", normalizeMsg(msg)}, clean, file, i+1)
			continue
		}
		// P0: callback / subscriber / listener failures
		if strings.Contains(lower, "subscriber failed") || strings.Contains(lower, "event listener failed") ||
			strings.Contains(lower, "listener failed") || strings.Contains(lower, "subscribe") && strings.Contains(lower, "failed") ||
			strings.Contains(lower, "exception caught during firing event") || strings.Contains(lower, "exception in event handler") ||
			strings.Contains(lower, "exception was thrown from a mod") {
			cause := lookAheadCause(lines, i, 25)
			msg := normalizeMsg(clean)
			if cause != "" {
				msg += "; " + normalizeMsg("Caused by: "+cause)
			}
			a.add(issueKey{"P0", "EventFailure", side, "", msg}, clean, file, i+1)
			continue
		}
		// P0: linkage / class errors anywhere
		if !strings.Contains(line, "[mixin/WARN]") && isLinkageLine(line) {
			detail := lookAheadFrame(lines, i, 15)
			if detail == "" {
				detail = lookAheadCause(lines, i, 15)
			}
			a.addDetail(issueKey{"P0", "LinkageError", side, inferMod(line), normalizeMsg(clean)}, clean, detail, file, i+1)
			continue
		}
		// P0: explicit registration failures
		if strings.Contains(lower, "failed to register") || strings.Contains(lower, "registration failed") ||
			strings.Contains(lower, "error registering") {
			a.add(issueKey{"P0", "RegistrationFailed", side, "", normalizeMsg(clean)}, clean, file, i+1)
			continue
		}

		// P1: DataFixer noise (aggregate by entity name normalized)
		if m := reDataFixer.FindStringSubmatch(line); m != nil {
			a.add(issueKey{"P1", "DataFixerMissing", side, "", "No data fixer registered for <entity>"},
				clean, file, i+1)
			continue
		}
		// P1: shader creation / compilation errors
		if strings.Contains(lower, "failed to create shader") ||
			(strings.Contains(lower, "failed to compile") && strings.Contains(lower, "shader")) {
			mod := inferMod(line)
			shader := ""
			if m := reShaderID.FindStringSubmatch(line); m != nil {
				shader = m[1]
			}
			msg := normalizeMsg(clean)
			if shader != "" {
				msg = "Failed to create shader " + shader
				if strings.Contains(lower, "vertex") {
					msg += ": Failed to compile vertex shader"
				} else if strings.Contains(lower, "fragment") {
					msg += ": Failed to compile fragment shader"
				}
			}
			a.add(issueKey{"P1", "ShaderError", side, mod, msg}, clean, file, i+1)
			continue
		}
		// P1: tag validation warnings
		if strings.Contains(line, "Not all defined tags for registry") {
			msg := clean
			if idx := strings.Index(msg, ": "); idx >= 0 {
				msg = msg[idx+2:]
			}
			a.add(issueKey{"P1", "MissingTags", side, "", normalizeMsg(msg)}, clean, file, i+1)
			continue
		}
		// P2: blockstate / model / texture warnings (aggregate by resource, not per variant)
		if m := reBlockstate.FindStringSubmatch(line); m != nil {
			res := m[1]
			rest := m[2]
			msg := normalizeMsg(clean)
			if strings.Contains(rest, "missing model for variant") {
				msg = "Exception loading blockstate definition: " + res + " (missing model for variant)"
			} else if idx := strings.Index(rest, "Unknown blockstate property: '"); idx >= 0 {
				prop := rest[idx+len("Unknown blockstate property: '"):]
				if end := strings.Index(prop, "'"); end >= 0 {
					prop = prop[:end]
				}
				msg = "Exception loading blockstate definition: " + res + " (Unknown blockstate property: " + prop + ")"
			}
			a.add(issueKey{"P2", "ModelWarning", side, inferMod(line), normalizeMsg(msg)}, clean, file, i+1)
			continue
		}
		if strings.Contains(line, "Missing textures in model") {
			mod := inferMod(line)
			msg := normalizeMsg(clean)
			if m := reMissingTex.FindStringSubmatch(line); m != nil {
				mod = modFromNamespace(m[1])
				msg = "Missing textures in model " + m[1] + ":" + m[2]
			}
			a.add(issueKey{"P2", "ModelWarning", side, mod, normalizeMsg(msg)}, clean, file, i+1)
			continue
		}
		if strings.Contains(line, "Missing particle sprites:") {
			mod := inferMod(line)
			msg := "Missing particle sprites"
			if mod != "" {
				msg += ": " + mod
			}
			a.add(issueKey{"P2", "ModelWarning", side, mod, msg}, clean, file, i+1)
			continue
		}
		if m := reModelLoad.FindStringSubmatch(line); m != nil {
			mod := inferMod(line)
			a.add(issueKey{"P2", "ModelWarning", side, mod, "Unable to load model: " + m[1]}, clean, file, i+1)
			continue
		}
		// P2: missing vanilla translations/assets from an incomplete local asset index
		if strings.Contains(line, "Failed to load translations") {
			sample := clean
			if cause := lookAheadCause(lines, i, 8); cause != "" {
				sample += " | Caused by: " + cause
			}
			a.add(issueKey{"P2", "TranslationWarning", side, "", normalizeMsg(clean)}, sample, file, i+1)
			continue
		}
		// P2: missing textures / sprites / sounds referenced by models or resources
		if strings.Contains(lower, "unable to resolve texture") || strings.Contains(lower, "missing sprite") ||
			strings.Contains(lower, "can't find texture") || strings.Contains(lower, "missing texture") {
			a.add(issueKey{"P2", "ResourceWarning", side, inferMod(line), normalizeMsg(clean)}, clean, file, i+1)
			continue
		}
		// P1: data pack / recipe / registry parse failures
		if strings.Contains(lower, "couldn't parse") || strings.Contains(lower, "couldn't load") ||
			strings.Contains(lower, "failed to parse") || strings.Contains(lower, "unknown registry key") ||
			strings.Contains(lower, "couldn't decode") || strings.Contains(lower, "error loading") ||
			strings.Contains(lower, "parse error") || strings.Contains(lower, "invalid resource location") ||
			strings.Contains(lower, "duplicate recipe") ||
			((lvl == "ERROR" || lvl == "FATAL") && strings.Contains(lower, "failed to load")) {
			a.add(issueKey{"P1", "DataPackParse", side, inferMod(line), normalizeMsg(clean)}, clean, file, i+1)
			continue
		}
		// P1: Java exceptions in errors / stack traces (keep top frame for detail).
		if !strings.HasPrefix(line, "at ") && !strings.HasPrefix(line, "Caused by:") &&
			(lvl == "ERROR" || lvl == "FATAL" || kind == kindJava || strings.Contains(line, "Exception in thread")) {
			if m := reJavaExc.FindStringSubmatch(line); m != nil {
				msg := m[1]
				if strings.TrimSpace(m[2]) != "" {
					msg += ": " + normalizeMsg(strings.TrimSpace(m[2]))
				}
				detail := lookAheadFrame(lines, i, 15)
				if detail == "" {
					detail = lookAheadCause(lines, i, 15)
				}
				a.addDetail(issueKey{"P1", "JavaException", side, inferMod(line), normalizeMsg(msg)},
					clean, detail, file, i+1)
				continue
			}
		}
		// P1: remaining ERROR lines
		if lvl == "ERROR" || lvl == "FATAL" {
			a.addDetail(issueKey{"P1", "Error", side, inferMod(line), normalizeMsg(clean)},
				clean, lookAheadFrame(lines, i, 10), file, i+1)
			continue
		}

		// P2: tick lag
		if strings.Contains(line, "Can't keep up!") {
			msg := normalizeMsg(clean)
			// Include the actual lag number in the message so it is not lost.
			if idx := strings.Index(clean, "Running "); idx >= 0 {
				msg = "Can't keep up! " + clean[idx:]
			}
			a.add(issueKey{"P2", "TickLag", side, "", msg}, clean, file, i+1)
			continue
		}
		// P2: startup timing markers
		if m := reDone.FindStringSubmatch(line); m != nil {
			a.add(issueKey{"P2", "StartupTime", side, "", "Server started: Done (" + m[1] + "s)"},
				clean, file, i+1)
			continue
		}
		if m := reLoadTook.FindStringSubmatch(line); m != nil {
			a.add(issueKey{"P2", "StartupTime", side, "", "Server load warning: Dedicated server took " + m[1] + " seconds to load"},
				clean, file, i+1)
			continue
		}
		// P2: known external/noise warnings
		if lvl == "WARN" {
			cat := "Warning"
			if strings.Contains(line, "mixin/WARN") || strings.Contains(strings.ToLower(line), "mixin") {
				cat = "MixinWarning"
			}
			if strings.Contains(lower, "failed to fetch") || strings.Contains(lower, "version checker failed") ||
				strings.Contains(lower, "failed to request yggdrasil") || strings.Contains(lower, "sslhandshake") ||
				strings.Contains(lower, "unknownhostexception") || strings.Contains(lower, "connection refused") ||
				strings.Contains(lower, "connect timed out") || strings.Contains(lower, "sockettimeout") {
				cat = "ExternalNetwork"
			}
			a.add(issueKey{"P2", cat, side, inferMod(line), normalizeMsg(clean)}, clean, file, i+1)
			continue
		}
		// P2: loader warnings
		if strings.Contains(clean, "[Puzzle] warning") || strings.Contains(clean, "warning:") {
			msg := normalizeMsg(clean)
			if strings.Contains(clean, "access widener not applied yet:") {
				msg = "warning: access widener not applied yet: <file>"
			} else {
				msg = reDigits.ReplaceAllString(msg, "<n>")
			}
			a.add(issueKey{"P2", "LoaderWarning", side, inferMod(clean), msg}, clean, file, i+1)
			continue
		}
	}
}

func lookAheadCause(lines []string, idx, max int) string {
	end := idx + max
	if end > len(lines) {
		end = len(lines)
	}
	for i := idx + 1; i < end; i++ {
		if m := reCause.FindStringSubmatch(lines[i]); m != nil {
			return strings.TrimSpace(m[1])
		}
	}
	return ""
}

func renderIssueMarkdown(rep IssueReport) string {
	var b strings.Builder
	b.WriteString("# Puzzle issue ledger\n\n")
	fmt.Fprintf(&b, "- generated_at: %s\n", rep.GeneratedAt)
	fmt.Fprintf(&b, "- logs: %s\n", strings.Join(rep.Logs, ", "))
	fmt.Fprintf(&b, "- total_lines: %d\n", rep.TotalLines)
	fmt.Fprintf(&b, "- counts: P0=%d P1=%d P2=%d\n\n", rep.Counts["P0"], rep.Counts["P1"], rep.Counts["P2"])
	for _, lvl := range []string{"P0", "P1", "P2"} {
		var group []Issue
		for _, it := range rep.Issues {
			if it.Level == lvl {
				group = append(group, it)
			}
		}
		if len(group) == 0 {
			continue
		}
		fmt.Fprintf(&b, "## %s\n\n", lvl)
		b.WriteString("| category | side | mod | count | message | detail | first_seen | sample |\n")
		b.WriteString("|---|---|---|---:|---|---|---|---|\n")
		for _, it := range group {
			msg := strings.ReplaceAll(it.Message, "|", "\\|")
			detail := strings.ReplaceAll(it.Detail, "|", "\\|")
			if len(detail) > 180 {
				detail = detail[:180]
			}
			sample := ""
			if len(it.Samples) > 0 {
				sample = strings.ReplaceAll(it.Samples[0], "|", "\\|")
				if len(sample) > 140 {
					sample = sample[:140]
				}
			}
			fmt.Fprintf(&b, "| %s | %s | %s | %d | %s | %s | %s | %s |\n",
				it.Category, it.Side, it.Mod, it.Count, msg, detail, strings.ReplaceAll(it.FirstSeen, "|", "\\|"), sample)
		}
		b.WriteString("\n")
	}
	if len(rep.Issues) == 0 {
		b.WriteString("No issues matched.\n")
	}
	return b.String()
}

// keep strconv import used if extended later
var _ = strconv.Itoa
