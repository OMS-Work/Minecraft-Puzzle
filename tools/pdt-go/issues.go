// Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
package main

import (
	"encoding/json"
	"fmt"
	"os"
	"path/filepath"
	"regexp"
	"sort"
	"strconv"
	"strings"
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
	Files     []string `json:"files,omitempty"`
	FirstSeen string   `json:"first_seen,omitempty"`
}

type issueKey struct {
	level, category, side, mod, message string
}

type IssueReport struct {
	GeneratedAt string         `json:"generated_at"`
	Logs        []string       `json:"logs"`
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
)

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
	it, ok := a.entries[key]
	if !ok {
		it = &Issue{Level: key.level, Category: key.category, Side: key.side, Mod: key.mod,
			Message: key.message}
		a.entries[key] = it
		a.order = append(a.order, key)
	}
	it.Count++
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
	a := newAnalyzer()
	for _, file := range files {
		abs, _ := filepath.Abs(file)
		rep.Logs = append(rep.Logs, rel(abs))
		data, err := os.ReadFile(file)
		if err != nil {
			fmt.Fprintf(os.Stderr, "pdt issues: read %s: %v\n", file, err)
			continue
		}
		lines := strings.Split(strings.ReplaceAll(string(data), "\r\n", "\n"), "\n")
		rep.TotalLines += len(lines)
		side := inferSide(file, string(data))
		analyzeLines(a, lines, file, side)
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
			if levelRank(lvl) <= failRank && rep.Counts[lvl] > 0 {
				return 1
			}
		}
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
		matches, _ := filepath.Glob(l)
		if len(matches) == 0 {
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
		// run dir layout: <dir>/logs/latest.log
		if fileExists(filepath.Join(p, "logs", "latest.log")) {
			add(filepath.Join(p, "logs", "latest.log"))
		}
		if fileExists(filepath.Join(p, "server.log")) {
			add(filepath.Join(p, "server.log"))
		}
		if fileExists(filepath.Join(p, "client.log")) {
			add(filepath.Join(p, "client.log"))
		}
		if fileExists(filepath.Join(p, "latest.log")) {
			add(filepath.Join(p, "latest.log"))
		}
	}
	if len(out) == 0 {
		patterns := []string{
			filepath.Join(root, "matrix", "packs", "*", "server.log"),
			filepath.Join(root, "matrix", "packs", "*", "client.log"),
			filepath.Join(root, "run-*", "logs", "latest.log"),
			filepath.Join(root, "logs", "latest.log"),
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

func analyzeLines(a *analyzer, lines []string, file, side string) {
	for i, raw := range lines {
		line := strings.TrimSpace(raw)
		if line == "" {
			continue
		}
		clean := stripPrefix(line)
		lvl := levelOf(line)
		lower := strings.ToLower(line)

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
			strings.Contains(lower, "listener failed") || strings.Contains(lower, "subscribe") && strings.Contains(lower, "failed") {
			cause := lookAheadCause(lines, i, 25)
			msg := normalizeMsg(clean)
			if cause != "" {
				msg += "; " + normalizeMsg("Caused by: "+cause)
			}
			a.add(issueKey{"P0", "EventFailure", side, "", msg}, clean, file, i+1)
			continue
		}
		// P0: linkage / class errors anywhere
		if strings.Contains(line, "NoClassDefFoundError") || strings.Contains(line, "NoSuchMethodError") ||
			strings.Contains(line, "NoSuchFieldError") || strings.Contains(line, "LinkageError") ||
			strings.Contains(line, "UnsupportedClassVersionError") {
			a.add(issueKey{"P0", "LinkageError", side, "", normalizeMsg(clean)}, clean, file, i+1)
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
		// P1: data pack / recipe / registry parse failures
		if strings.Contains(lower, "couldn't parse") || strings.Contains(lower, "couldn't load") ||
			strings.Contains(lower, "failed to parse") || strings.Contains(lower, "unknown registry key") ||
			strings.Contains(lower, "couldn't decode") || strings.Contains(lower, "error loading") ||
			strings.Contains(lower, "parse error") ||
			((lvl == "ERROR" || lvl == "FATAL") && strings.Contains(lower, "failed to load")) {
			a.add(issueKey{"P1", "DataPackParse", side, inferMod(line), normalizeMsg(clean)}, clean, file, i+1)
			continue
		}
		// P1: remaining ERROR lines
		if lvl == "ERROR" || lvl == "FATAL" {
			a.add(issueKey{"P1", "Error", side, inferMod(line), normalizeMsg(clean)}, clean, file, i+1)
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
				strings.Contains(lower, "failed to request yggdrasil") || strings.Contains(lower, "sslhandshake") {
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
		b.WriteString("| category | side | mod | count | message | sample |\n")
		b.WriteString("|---|---|---|---:|---|---|\n")
		for _, it := range group {
			msg := strings.ReplaceAll(it.Message, "|", "\\|")
			sample := ""
			if len(it.Samples) > 0 {
				sample = strings.ReplaceAll(it.Samples[0], "|", "\\|")
				if len(sample) > 180 {
					sample = sample[:180]
				}
			}
			fmt.Fprintf(&b, "| %s | %s | %s | %d | %s | %s |\n",
				it.Category, it.Side, it.Mod, it.Count, msg, sample)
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
