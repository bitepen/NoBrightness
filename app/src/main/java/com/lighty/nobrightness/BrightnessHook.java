package com.lighty.nobrightness;

import android.view.Window;
import android.view.WindowManager;

import java.lang.reflect.Method;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class BrightnessHook implements IXposedHookLoadPackage {


    private static final String TAG = "NoBrightness";


    private static final float SYSTEM_DEFAULT =
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;


    private static boolean installed = false;



    @Override
    public void handleLoadPackage(
            XC_LoadPackage.LoadPackageParam lpparam)
            throws Throwable {


        String packageName =
                lpparam.packageName;


        // 不处理系统进程
        if ("android".equals(packageName)) {
            return;
        }


        // 防止影响 LSPosed 自身
        if (packageName.startsWith("org.lsposed")) {
            return;
        }


        installHooks(lpparam.classLoader);

    }



    private synchronized void installHooks(
            ClassLoader classLoader) {


        if (installed) {
            return;
        }


        installed = true;


        hookWindowAttributes();


        hookWindowManagerGlobal(
                classLoader
        );

    }




    /**
     * 第一层：
     * Window.setAttributes()
     */
    private void hookWindowAttributes() {


        try {


            XposedHelpers.findAndHookMethod(
                    Window.class,
                    "setAttributes",
                    WindowManager.LayoutParams.class,
                    new XC_MethodHook() {


                        @Override
                        protected void afterHookedMethod(
                                MethodHookParam param)
                                throws Throwable {


                            resetBrightness(
                                    param.args[0]
                            );

                        }
                    }
            );


            log("Window.setAttributes hooked");


        } catch (Throwable t) {


            XposedBridge.log(
                    TAG + ": setAttributes failed "
                            + t
            );

        }

    }




    /**
     * 第二层：
     * WindowManagerGlobal.updateViewLayout()
     */
    private void hookWindowManagerGlobal(
            ClassLoader classLoader) {


        try {


            Class<?> clazz =
                    XposedHelpers.findClass(
                            "android.view.WindowManagerGlobal",
                            classLoader
                    );


            XposedBridge.hookAllMethods(
                    clazz,
                    "updateViewLayout",
                    new XC_MethodHook() {


                        @Override
                        protected void beforeHookedMethod(
                                MethodHookParam param)
                                throws Throwable {


                            for (Object arg :
                                    param.args) {


                                resetBrightness(arg);

                            }

                        }

                    }
            );


            log("WindowManagerGlobal.updateViewLayout hooked");


        } catch (Throwable t) {


            XposedBridge.log(
                    TAG
                            + ": updateViewLayout failed "
                            + t
            );

        }

    }





    private void resetBrightness(
            Object obj) {


        if (!(obj instanceof WindowManager.LayoutParams)) {
            return;
        }


        WindowManager.LayoutParams lp =
                (WindowManager.LayoutParams) obj;



        if (lp.screenBrightness > 0.0f) {


            lp.screenBrightness =
                    SYSTEM_DEFAULT;


        }

    }




    private void log(String msg) {

        XposedBridge.log(
                TAG + ": " + msg
        );

    }


}
