package com.dsh.flipclock

/** 同一进程内由 Activity 维护的前台可见状态，供充电服务判断是否需要拉起界面。 */
object AppVisibility {
    @Volatile
    var foreground: Boolean = false
}
