# Stickman port (LabsWill Stage 2) — keep rules for code reached by name, not by reference.
#
# stickd is started BY NAME from the ensure script running as shell:
#   CLASSPATH=<launcher apk> app_process /system/bin --nice-name=stickd \
#       com.gathin.tvhome.stickman.daemon.Stickd /data/local/tmp/labswill
# R8 would otherwise strip or rename the entry point (nothing in the app references it) and
# the daemon would silently never start. The whole daemon package is kept with it: its
# feature handlers (AutoKill, Sleep, TaskSampler, AppInstaller) are wired by constructor
# calls from Stickd.main and dispatch spool action ids as strings, and daemon.Injector
# reaches hidden framework APIs reflectively.
-keep class com.gathin.tvhome.stickman.daemon.** { *; }

# The app-side bridge/manager components (BridgeService, BootJob, BootReceiver,
# FadeReceiver, ManagerActivity) are manifest components, which the Android Gradle plugin
# already keeps; everything else in com.gathin.tvhome.stickman is referenced directly from
# compiled code, so R8 reachability covers it and no further rules are needed.
