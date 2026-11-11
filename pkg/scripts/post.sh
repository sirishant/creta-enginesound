#!/system/bin/sh
export PATH=/data/nemesis/bin:/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin
export LD_LIBRARY_PATH=/vendor/lib:/system/lib
am broadcast -a dev.sirishant.enginesound.creta.START >/dev/null 2>&1
exit 0
