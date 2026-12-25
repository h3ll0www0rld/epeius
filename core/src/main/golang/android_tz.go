//go:build android

package main

/*
#include <time.h>
*/
import "C"

import "time"

func syncLocalTimeZone() {
	C.tzset()
	var currentT C.time_t
	var currentTM C.struct_tm
	C.time(&currentT)
	C.localtime_r(&currentT, &currentTM)
	tzOffset := int(currentTM.tm_gmtoff)
	tz := C.GoString(currentTM.tm_zone)
	if tz == "" {
		tz = "Local"
	}
	time.Local = time.FixedZone(tz, tzOffset)
}

func init() {
	syncLocalTimeZone()
}
