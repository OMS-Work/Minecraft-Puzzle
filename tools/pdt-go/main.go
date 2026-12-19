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
	"flag"
	"fmt"
	"io"
	"os"
	"path/filepath"
	"strings"
)

const pdtVersion = "1.2.0"

var root string

func init() {
	root = resolveRoot()
}

func resolveRoot() string {
	if v := os.Getenv("PDT_ROOT"); v != "" {
		if abs, err := filepath.Abs(v); err == nil {
			return abs
		}
		return v
	}
	if wd, err := os.Getwd(); err == nil {
		cur := wd
		for {
			if fileExists(filepath.Join(cur, "tools", "pdt-go", "go.mod")) ||
				(fileExists(filepath.Join(cur, "pdt")) && fileExists(filepath.Join(cur, "puzzle"))) {
				return cur
			}
			parent := filepath.Dir(cur)
			if parent == cur {
				break
			}
			cur = parent
		}
	}
	if exe, err := os.Executable(); err == nil {
		cur := filepath.Dir(exe)
		for {
			if fileExists(filepath.Join(cur, "tools", "pdt-go", "go.mod")) {
				return cur
			}
			parent := filepath.Dir(cur)
			if parent == cur {
				break
			}
			cur = parent
		}
	}
	wd, _ := os.Getwd()
	return wd
}

func fileExists(p string) bool {
	st, err := os.Stat(p)
	return err == nil && !st.IsDir()
}

func dirExists(p string) bool {
	st, err := os.Stat(p)
	return err == nil && st.IsDir()
}

func rel(p string) string {
	if r, err := filepath.Rel(root, p); err == nil {
		return filepath.ToSlash(r)
	}
	return p
}

// multiFlag is a repeatable string flag.
type multiFlag []string

func (m *multiFlag) String() string { return strings.Join(*m, ",") }
func (m *multiFlag) Set(v string) error {
	*m = append(*m, v)
	return nil
}

func newFlagSet(name string) *flag.FlagSet {
	fs := flag.NewFlagSet(name, flag.ContinueOnError)
	fs.SetOutput(os.Stderr)
	return fs
}

func usage(w io.Writer) {
	fmt.Fprintf(w, `PDT — Puzzle Development Tool (Go %s)

Usage: pdt <command> [flags]

Commands:
  pick     sample 1.21.1 mods from local mod pools
  matrix   run the mixed-loader mod matrix (server/client)
  issues   analyze logs and build a P0/P1/P2 issue ledger
  missing  scan mods for missing API classes
  audit    code-health audit (Go/Java/Python/shell + stale tool refs)
  doctor   check local Puzzle dev environment and artifacts
  package  build dist/Puzzle-<version>.zip
  status   summarize matrix/issues/audit/package state
`, pdtVersion)
}

func main() {
	if len(os.Args) < 2 {
		usage(os.Stderr)
		os.Exit(2)
	}
	cmd := os.Args[1]
	args := os.Args[2:]
	var code int
	switch cmd {
	case "pick":
		code = cmdPick(args)
	case "matrix":
		code = cmdMatrix(args)
	case "issues":
		code = cmdIssues(args)
	case "missing":
		code = cmdMissing(args)
	case "audit":
		code = cmdAudit(args)
	case "doctor":
		code = cmdDoctor(args)
	case "package":
		code = cmdPackage(args)
	case "status":
		code = cmdStatus(args)
	case "-h", "--help", "help":
		usage(os.Stdout)
		code = 0
	case "-v", "--version", "version":
		fmt.Printf("pdt %s\n", pdtVersion)
		code = 0
	default:
		fmt.Fprintf(os.Stderr, "pdt: unknown command %q\n", cmd)
		usage(os.Stderr)
		code = 2
	}
	os.Exit(code)
}
