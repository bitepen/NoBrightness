package com.lighty.nobrightness;

import android.os.Parcel;
import android.view.WindowManager;

import java.util.concurrent.atomic.AtomicBoolean;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class BrightnessHook implements IXposedHookLoadPackage {

    private static final String TAG = "NoBrightness";
    private static final String KEY_ORIGINAL_BRIGHTNESS = "orig_brightness";
    private static final AtomicBoolean HOOKED = new AtomicBoolean(false);

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        // 兜底跳过系统框架，防止误勾选造成异常
        if ("android".equals(lpparam.packageName)) {
            return;
        }

        // LayoutParams 位于 BootClassLoader，每个进程只需 Hook 一次
        if (!HOOKED.compareAndSet(false, true)) {
            return;
        }

        try {
            XposedHelpers.findAndHookMethod(
                    WindowManager.LayoutParams.class,
                    "writeToParcel",
                    Parcel.class,
                    int.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            WindowManager.LayoutParams lp = (WindowManager.LayoutParams) param.thisObject;
                            if (lp.screenBrightness >= 0.0f) {
                                param.setObjectExtra(KEY_ORIGINAL_BRIGHTNESS, lp.screenBrightness);
                                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
                            }
                        }

                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Object original = param.getObjectExtra(KEY_ORIGINAL_BRIGHTNESS);
                            if (original instanceof Float) {
                                ((WindowManager.LayoutParams) param.thisObject).screenBrightness = (Float) original;
                            }
                        }
                    }
            );
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": hook writeToParcel failed: " + t);
        }
    }
}