#!/system/bin/sh
# Fade FPS Boost - root tweaks.
# Built from "CPU-GPU Tweak" (TheXnOp1) and "KyrooS" (koneko_dev x dcx400).
# Usage: sh root_tweaks.sh apply|revert <game package> <kill apps 0/1> <ignore thermal 0/1>
# Everything that gets changed is saved in $S first, and `revert` puts it back.

exec </dev/null          # never wait on (or swallow) the caller's stdin
MODE="$1"; PKG="$2"; KILL="$3"; THERMAL="$4"
D=/data/local/tmp/fadeboost
S="$D/state"
mkdir -p "$D" 2>/dev/null

saveprop() { echo "prop $1 $(getprop "$1")" >> "$S"; }
setp()     { saveprop "$1"; setprop "$1" "$2" 2>/dev/null; }
setf()     { [ -w "$1" ] || return 0; echo "file $1 $(cat "$1" 2>/dev/null)" >> "$S"; echo "$2" > "$1" 2>/dev/null; }

revert() {
  [ -f "$S" ] || return 0
  while read -r kind a b c; do
    case "$kind" in
      prop)       setprop "$a" "$b" 2>/dev/null ;;
      gov)        echo "$b" > "$a/scaling_governor" 2>/dev/null
                  [ -n "$c" ] && echo "$c" > "$a/scaling_min_freq" 2>/dev/null ;;
      file)       echo "$b${c:+ $c}" > "$a" 2>/dev/null ;;
      fixedperf)  cmd power set-fixed-performance-mode-enabled false </dev/null >/dev/null 2>&1 ;;
      deviceidle) cmd deviceidle enable </dev/null >/dev/null 2>&1 ;;
      gamemode)   cmd game reset "$PKG" </dev/null >/dev/null 2>&1 ;;
      thermal)    cmd thermalservice reset </dev/null >/dev/null 2>&1 ;;
      gsetting)   settings delete global "$a" </dev/null >/dev/null 2>&1 ;;
    esac
  done < "$S"
  rm -f "$S"
}

apply() {
  [ -f "$S" ] && revert          # leftovers from a crashed session: go back to the originals first
  : > "$S"

  # ---- CPU (CPU-GPU Tweak): performance governor, minimum frequency = maximum ----
  for c in /sys/devices/system/cpu/cpu[0-9]*/cpufreq; do
    [ -f "$c/scaling_governor" ] || continue
    echo "gov $c $(cat "$c/scaling_governor") $(cat "$c/scaling_min_freq" 2>/dev/null)" >> "$S"
    echo performance > "$c/scaling_governor" 2>/dev/null
    [ -f "$c/cpuinfo_max_freq" ] && cat "$c/cpuinfo_max_freq" > "$c/scaling_min_freq" 2>/dev/null
  done
  setf /sys/module/cpu_boost/parameters/input_boost_enabled 1
  setf /sys/module/cpu_boost/parameters/dynamic_stune_boost 1
  setf /sys/module/cpu_boost/parameters/input_boost_ms 100

  # ---- GPU (CPU-GPU Tweak): Adreno governor ----
  setf /sys/class/kgsl/kgsl-3d0/devfreq/governor performance

  # ---- Power / game mode (CPU-GPU Tweak) ----
  cmd power set-fixed-performance-mode-enabled true >/dev/null 2>&1 && echo fixedperf >> "$S"
  cmd deviceidle disable >/dev/null 2>&1 && echo deviceidle >> "$S"
  cmd game mode performance "$PKG" >/dev/null 2>&1 && echo gamemode >> "$S"

  # ---- Graphics properties (KyrooS "prop" + CPU-GPU Tweak) ----
  for kv in \
    debug.egl.hw=1 debug.sf.hw=1 debug.sf.multithreaded_present=1 debug.sf.use_frame_rate_priority=1 \
    debug.sf.predict_hwc_composition_strategy=1 debug.sf.send_early_power_session_hint=true \
    debug.sf.send_late_power_session_hint=true debug.sf.enable_adpf_cpu_hint=true \
    debug.hwui.use_hint_manager=true debug.sf.enable_planner_prediction=true \
    debug.sf.normalize_hint_session_durations=true debug.hwc.normalize_hint_session_durations=true \
    debug.egl.swapinterval=0 debug.hwui.render_ahead=2 debug.performance.tuning=1 \
    debug.performance.force_high_perf=1 debug.performance.rendering=1 ; do
    setp "${kv%%=*}" "${kv#*=}"
  done

  # Renderer backend: follow whatever HWUI already uses (KyrooS "vkgl")
  if [ "$(getprop debug.hwui.renderer)" = skiavk ]; then
    RP="debug.renderengine.vulkan=true debug.renderengine.backend=skiavkthreaded debug.stagefright.renderengine.backend=skiavkthreaded debug.hwui.initialize_gl_always=false debug.hwui.early_preload_gl_context=false"
  else
    RP="debug.vulkan.enable_callback=false debug.renderengine.vulkan=false debug.renderengine.backend=skiaglthreaded debug.stagefright.renderengine.backend=skiaglthreaded debug.hwui.initialize_gl_always=true debug.hwui.early_preload_gl_context=true"
  fi
  for kv in $RP; do setp "${kv%%=*}" "${kv#*=}"; done

  # ---- Less profiling / tracing overhead (KyrooS "silent-trace" + customize.sh) ----
  for kv in debug.egl.profiler=false debug.egl.profiler.perfetto=false debug.vulkan.profiler=false; do
    setp "${kv%%=*}" "${kv#*=}"
  done
  settings put global battery_stats_constants track_cpu_times_by_proc_state=false,track_cpu_active_cluster_time=false,read_binary_cpu_time=false >/dev/null 2>&1 \
    && echo "gsetting battery_stats_constants" >> "$S"
  settings put global binder_calls_stats enabled=false,detailed_tracking=false,collect_latency_data=false,track_calling_uid=false >/dev/null 2>&1 \
    && echo "gsetting binder_calls_stats" >> "$S"

  # ---- Optional: ignore the thermal state (CPU-GPU Tweak). Risky: the phone may get very hot. ----
  if [ "$THERMAL" = 1 ]; then
    cmd thermalservice override-status 0 >/dev/null 2>&1 && echo thermal >> "$S"
  fi

  # ---- Optional: stop idle background apps (KyrooS "nupid" / "app-stopper") ----
  if [ "$KILL" = 1 ]; then
    IME=$(settings get secure default_input_method | cut -d/ -f1)
    HOMEPKG=$(cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -n1 | cut -d/ -f1)
    SYSPKGS=$(pm list packages -s | cut -d: -f2)
    ps -A -o USER,NAME | grep '^u0_' | awk '{print $2}' | sort -u | while read -r p; do
      p="${p%%:*}"
      case "$p" in ""|"$PKG"|"$IME"|"$HOMEPKG"|com.mojang.*|com.fade.*) continue ;; esac
      echo "$SYSPKGS" | grep -Fxq "$p" && continue
      b=$(am get-standby-bucket "$p" </dev/null 2>/dev/null)
      case "$b" in ''|*[!0-9]*) continue ;; esac
      [ "$b" -gt 20 ] && am force-stop "$p" </dev/null >/dev/null 2>&1
    done
  fi
}

case "$MODE" in
  apply)  apply ;;
  revert) revert ;;
esac
exit 0
