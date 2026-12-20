# Build Git From Scratch (Java)

A complete, modular implementation of **Git from scratch** in pure Java 21 (zero external runtime dependencies), following a clean **Low-Level Design (LLD)** with separation of concerns across core objects, content-addressable storage, staging index, diff/merge engine, smart HTTP packfile transport, and CLI commands.

---

## Architecture

```mermaid
flowchart TD
    CLI["git.Main (CLI Entry Point)"] --> Registry["git.commands.CommandRegistry"]
    Registry --> Plumbing["Plumbing Commands\n(hash-object, cat-file, ls-tree,\nwrite-tree, commit-tree, update-ref, rev-parse)"]
    Registry --> Porcelain["Porcelain Commands\n(init, add, rm, status, commit, log,\nbranch, checkout, diff, merge, tag, reset, clone, config)"]

    Porcelain --> Repo["git.core.Repository\n(.git layout, HEAD, refs, config)"]
    Plumbing --> Repo
    Porcelain --> Index["git.index.Index\n(.git/index staging area)"]
    Porcelain --> Diff["git.diff.DiffEngine\n(LCS unified diff)"]
    Porcelain --> Merge["git.diff.MergeEngine\n(LCA + 3-way merge)"]
    Porcelain --> Remote["git.remote.HttpTransport\n& PackfileParser (PACK v2 + deltas)"]

    Repo --> Store["git.core.ObjectStore\n(.git/objects/xx/yyyy... zlib + SHA-1)"]
    Store --> Objects["git.core.GitObject\n(Blob | Tree | Commit | Tag)"]
```

---

## Core Git Concepts Explained

1. **Content-Addressable Object Store (`.git/objects/`)**
   - Every object is stored by the **SHA-1 hash** of its header (`<type> <size>\0`) + body, compressed with **zlib**.
   - **Blob**: Raw file bytes (no filename or metadata).
   - **Tree**: Directory snapshot mapping file modes, names, and child Blob/Tree SHA-1s.
   - **Commit**: Snapshot pointer (`tree`), parent commit(s) (`parent`), author/committer signatures, and commit message.
   - **Tag**: Annotated reference pointing to a commit/object with tagger metadata.

2. **The Staging Area / Index (`.git/index`)**
   - Tracks staged files (`mode`, `sha1`, `size`, `mtime`, `path`) between the working tree and the next commit.
   - `git add` hashes files into Blobs and records them in the Index; `git commit` converts the Index into hierarchical `Tree` objects.

3. **References & `HEAD` (`.git/refs/` & `.git/HEAD`)**
   - Branches (`refs/heads/<name>`) and tags (`refs/tags/<name>`) are plain files storing 40-character SHA-1s.
   - `HEAD` is either a symbolic ref (`ref: refs/heads/main`) or a detached SHA-1.

4. **Diff & 3-Way Merge (`DiffEngine` & `MergeEngine`)**
   - **Diff**: Uses Longest Common Subsequence (LCS) to compute line-by-line unified diffs.
   - **Merge**: Uses BFS to find the Lowest Common Ancestor (merge base). Supports **fast-forward** merges and **3-way merges** with `<<<<<<<`, `=======`, `>>>>>>>` conflict markers.

5. **Remote Clone & Packfiles (`HttpTransport` & `PackfileParser`)**
   - Speaks Git Smart HTTP (`/info/refs?service=git-upload-pack` and `/git-upload-pack`).
   - Parses **PACK v2** binary streams and reconstructs `OBJ_OFS_DELTA` and `OBJ_REF_DELTA` objects.

---

## Build & Run

```powershell
# Compile
$files = Get-ChildItem -Recurse -Filter "*.java" "src/main/java" | ForEach-Object { Resolve-Path -Relative $_.FullName }
javac -d "target/classes" $files

# Run CLI
java -cp "target/classes" git.Main help
java -cp "target/classes" git.Main init
java -cp "target/classes" git.Main status

# Run End-to-End Tests
javac -cp "target/classes" -d "target/test-classes" "src/test/java/git/GitEndToEndTest.java"
java -cp "target/classes;target/test-classes" git.GitEndToEndTest
```
