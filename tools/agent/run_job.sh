#!/usr/bin/env bash
# run_job.sh <root> <jobs/id> <plan> <resolution>: edit and render one job. Called by sm-agent-job as an
# unprivileged user with an empty environment; <root> holds src/, host/ and out/.
set -uo pipefail
root=$1 job=$2 plan=$3 res=$4; out="$root/out"; cd "$root/src"
export SMAGENT_HOST="$root/host" SMAGENT_LIBRARY="$root/src/agent-library"
tool="$root/src/agent/sm-agent"
(
  set -e
  cd "$job"
  # no job-supplied scripts are ever executed; "synthetic": true asks for the project's own test inputs
  if python3 -c 'import json,sys;sys.exit(0 if json.load(open("job.json")).get("synthetic") else 1)'; then
    bash "$root/src/agent/examples/amv/make_inputs.sh" inputs
  fi
  "$tool" run "$plan" --log "$out/log.json" --json
  final=$(python3 -c 'import json,sys;print(json.load(open(sys.argv[1]))["output"])' "$plan")
  "$tool" validate "$final" --json
  cp "$final" "$out/final.ampkg"
  start=$SECONDS
  "$tool" render "$final" --out "$out/render.mp4" ${res:+--resolution "$res"} --json
  echo "render_seconds $((SECONDS - start))"
) > "$out/job.log" 2>&1
