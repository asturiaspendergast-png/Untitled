# StitchRIP 0.4.0 — command reference

Generated from the command registry (`python -m stitchreaperos.terminal.shell --commands`).
Editing this file by hand is pointless: it is rewritten from the code.

## core — shell and discovery

### `alias`

list, print or define command aliases

```
alias [name[=value] ...]
```

An alias substitutes the first word of a command. It is saved to the config file and restored next session. Values may contain spaces: alias ll='ls -l'.

### `apropos`

search command names and descriptions

```
apropos <word>
```

Case-insensitive search across names, summaries, usage and detail text.

### `exec`

replace this shell with an external command

```
exec <command> [args ...]
```

On success the process image is replaced: there is no shell to return to, and the exit status is the child's. Builtins and aliases are refused, because replacing a process with a Python function is not a thing. If the exec itself fails, the shell stays alive and returns 126 or 127.

### `exit`

leave the shell, with an optional status

```
exit [code]
```
Aliases: `quit, logout`

With no argument, exits with the status of the last command. A given code is masked to 0-255, so it means what a parent process expects.

### `help`

list commands, or explain one

```
help [command|--all|--json]
```
Aliases: `?`

Without arguments, lists every command by group. With a group name, lists that group. With a command name, shows its usage and description. --all prints the full reference through the pager; --json emits the registry for tooling.

### `history`

numbered history; edit, clear or write it now

```
history [n] | history -c | history -w | history -d N | history -s LINE
```

Replay with !n, or !! for the previous line. -d removes one entry by its number; -s appends LINE without running it. The file lives next to the config and honours history_size, history_dedupe and history_ignore_space.

### `return`

leave the current sourced file with a status

```
return [status]
```

Only valid while a script is being sourced. With no argument it uses the previous command's status. The status is masked to 0-255.

### `shift`

drop leading script arguments

```
shift [n]
```

Removes the first n positional arguments (default 1). The arguments are restored when the sourced file returns.

### `test`

evaluate a file, string or number condition

```
test EXPR | [ EXPR ]
```
Aliases: `[`

Supports !, -e/-f/-d/-r/-w/-x/-s/-L/-p/-S/-b/-c/-t, -z, -n, -v, =, != and the integer comparisons -eq/-ne/-lt/-le/-gt/-ge. Shell operators such as < and > are left to the host shell.

### `type`

say how a name would be run

```
type [-a] <name> ...
```

Resolution order: user alias, then StitchRIP builtin, then a path search. This is the truthful version of which: it also finds builtins and aliases.

### `unalias`

remove one alias, or all of them

```
unalias <name> ... | unalias -a
```

### `which`

resolve a name and print where it would run

```
which [-a] <name> ...
```

Resolves in the same order as type: user alias, StitchRIP builtin, then PATH. An external answer is an absolute path plus the source; a missing name returns 1. With -a, every PATH match is printed.

## session — directories, environment, configuration

### `cd`

change directory; cd - returns to the previous one

```
cd [dir|-]
```

### `config`

show, change or locate the saved settings

```
config [show|path|get KEY|set KEY VALUE|reset]
```

The file is JSON, written atomically. An unreadable file is moved aside rather than overwritten, and unknown keys are reported by doctor.

### `dirs`

show or clear the directory stack

```
dirs [-c]
```

The current directory is printed first, then the stack from newest to oldest.

### `echo`

print arguments; -n omits the newline, -e expands escapes

```
echo [-n] [-e] [text ...]
```

### `env`

print the exported environment, or one variable

```
env [NAME]
```

Only exported variables appear here. A variable created with set stays out of this list until export promotes it.

### `export`

show or set an environment variable for child processes

```
export [NAME[=value] ...]
```

With no arguments, lists the exported environment. export NAME promotes a shell variable; NAME=value sets both the variable and the environment. Values are inherited by every external command started from this session.

### `log`

capture a command audit for this session

```
log [start|stop|status|path]
```

Records each command, its exit status, and external program output with a gutter. While auditing, external children see a pipe rather than a terminal, so full-screen programs should be run with the audit stopped. For the untranslated byte stream, start the emulator with --transcript FILE.

### `popd`

return to the directory pushed before this one

```
popd
```

### `prompt`

choose how much the prompt shows

```
prompt [auto|full|short|minimal]
```

auto uses full at 72+ columns, short at 40+, minimal below. The choice is saved. The prompt is measured against the real window width and never wraps.

### `pushd`

push the current directory and change to another

```
pushd [dir]
```

With no argument, swap the current directory with the top of the stack. The stack belongs to this shell and is not the same thing as cd history.

### `pwd`

print the working directory

```
pwd
```

### `read`

read one line into shell variables

```
read [-r] [-p PROMPT] [NAME ...]
```
Reads pipeline input.

A pipeline supplies the line; otherwise an interactive shell reads from the terminal. The last name receives the rest of the line, so read LINE keeps spaces. -r keeps backslashes literal.

### `set`

show or set a shell variable

```
set [NAME[=value] ...]
```

Shell variables belong to this session. They are not visible to child processes until export NAME promotes one. `set` with no arguments lists them sorted.

### `source`

run commands from a file in this shell

```
source [--strict] <file> [args ...]
```
Aliases: `.`

Lines starting with # are comments; blank lines are ignored. A failing line is reported as file:line: status. --strict stops at the first failure instead of continuing. A sourced file shares this shell's directory, aliases and variables. Arguments become $1, $2, ... and are restored when it returns. Recursion is refused.

### `theme`

list, switch or auto-detect the palette

```
theme [name|auto|next|prev]
```

Palettes are rendered for the colour depth the terminal reports: truecolour, 256, 16, or none. auto picks mono on a monochrome terminal.

### `unset`

remove a variable and its exported value

```
unset <NAME> ...
```

## system — identity, capabilities, health

### `about`

what StitchReaperOS and StitchRIP are

```
about
```

### `boot`

replay the boot frames, list or run the boot chain

```
boot [--list | --run] [DIRECTORY]
```

With no option, replays the splash and the five stages. --list shows the recognised *.stitch files in stage order without running them; --run sources them through the shell in firmware, kernel, vfs, session, shell order and stops at the first failing stage. The directory defaults to $STITCHRIP_BOOT_DIR or /etc/stitch; a missing chain is reported, not invented.

### `caps`

what this terminal supports, and why

```
caps [--json]
```
Aliases: `term`

Every adaptive decision reads this. depth_reason names the rule that chose the colour depth, so an unexpected monochrome session can be explained rather than guessed at. --json emits the same facts with stable keys, for scripts and bug reports.

### `clear`

clear the screen

```
clear
```
Aliases: `cls`

### `doctor`

diagnose the environment with concrete fixes

```
doctor [--json]
```

Exit status 1 if any check failed, 0 otherwise. Warnings do not fail: they are the degradations this shell is designed to survive. --json emits the same checks, states and fixes for a tool to consume.

### `fetch`

a system card, sized to the window

```
fetch
```
Aliases: `neofetch`

The logo is drawn with the same 5x7 font as the boot frames. Below 60 columns the logo is dropped rather than wrapped into noise.

### `keys`

the keys that do something here

```
keys
```

Readline bindings apply when the shell is interactive. Emulator keys apply to the outer glass and cannot be seen by the child; that is why detach is Ctrl-].

### `mount`

list, bind or create virtual mounts

```
mount [--list] [--read-only] SOURCE MOUNTPOINT | mount --memory MOUNTPOINT
```

Mounts are session-local. A host mount binds an existing directory at an absolute virtual path; a memory mount is an independent in-memory tree. The longest mount point wins, read-only mounts refuse writes, and unmounting a parent is refused while a child mount remains. Existing file builtins and child processes still use host paths; use vfs to inspect the virtual tree.

### `status`

session, host and terminal facts

```
status
```
Aliases: `st`

### `umount`

remove a virtual mount

```
umount MOUNTPOINT
```
Aliases: `unmount`

A mount with a mounted child is refused; unmount the child first. The operation only changes the session's virtual namespace; it never deletes the host directory or memory contents.

### `ver`

shell and host versions

```
ver
```
Aliases: `version`

## tools — measurement and inspection

### `banner`

draw text in the boot font

```
banner [text ...]
```

Uses the same 5x7 bitmap font as the splash frames, so what you see here is the font the PNGs use. Refuses text wider than the window instead of wrapping art.

### `calc`

evaluate arithmetic safely

```
calc <expression>
```

Supports + - * / // % **, parentheses, comparisons are not allowed, and the functions abs round min max sum int float sqrt log log2 log10 exp sin cos tan asin acos atan atan2 floor ceil trunc degrees radians hypot. Constants: pi e tau. There is no eval(): the expression is parsed to an AST and only arithmetic nodes run.

### `dump`

hex dump a file or pipeline input

```
dump [file|-]
```
Reads pipeline input.

Eight bytes per line on narrow terminals, sixteen otherwise, with an ASCII gutter that never lies about the bytes. Offsets are hexadecimal.

### `hash`

hash a file or pipeline input

```
hash [-a sha256|sha1|md5] [file|-]
```
Reads pipeline input.

Streams in 128 KiB blocks, so a large file costs memory in one block. With no file and no pipeline, prints usage instead of blocking on stdin.

### `page`

page text that is taller than the window

```
page [file]
```
Reads pipeline input.

Reads a file or pipeline input. In a terminal it pauses every screenful: space, enter or n continues, q quits. When output is captured it behaves like cat, which is what a pipe wants.

### `time`

measure a command's real, user and system time

```
time [--json] [--repeat N] <command> ...
```

Builtins are measured in-process; external commands through wait4-style child accounting. The measured command's exit status is returned. The command gives up nothing to time it: pipes still pipe, full-screen programs still run. --json captures the command's stdout and emits one JSON object instead of the human line; because it captures, a full-screen program is not usable with it. --repeat N runs it N times and reports every run plus the mean and spread.

### `vfs`

inspect or modify files through virtual mounts

```
vfs [ls|cat|write|mkdir|remove|rmdir|resolve] [PATH] [TEXT ...]
```

With no subcommand, lists the mount table. ls, cat, write, mkdir, remove and rmdir operate through the longest matching mount and respect read-only mounts. write takes its text from arguments or a pipeline. resolve prints the winning mount and the host path, when the backend has one.
