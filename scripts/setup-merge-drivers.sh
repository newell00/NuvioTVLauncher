#!/usr/bin/env bash
# Turns on the "ours" merge driver used in .gitattributes: files that are wholly ours keep our version in a
# merge instead of stopping on a conflict. Run once per clone (LAUNCHER_RULES.md section 2).
git config merge.ours.driver true
echo "merge=ours driver enabled."
