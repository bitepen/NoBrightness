package com.lighty.nobrightness;

import android.util.Log;
import android.view.Window;
import android.view.WindowManager;

import java.lang.reflect.Method;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

public final class Main extends XposedModule {

    private static final String TAG = "NoBrightness";

    private static final float DEFAULT_BRIGHTNESS = -1.0f;

    private static final String HOOK_SET_ATTRIBUTES =
            "window_set_attributes";

    private static final String HOOK_UPDATE_VIEW_LAYOUT =
            "window_manager_update_view_layout";


    private boolean setAttributesInstalled;
    private boolean updateViewLayoutInstalled;


    @Override
    public void onPackageLoaded(
            XposedModuleInterface.PackageLoadedParam param) {

        String packageName = param.getPackageName();


        // 不处理 Android Framework 自身
        if ("android".equals(packageName)) {
            return;
        }

        // 避免影响 LSPosed 相关组件
        if (packageName.startsWith("org.lsposed")) {
            return;
        }


        installHooks();

    }


    private synchronized void installHooks() {

        if (!setAttributesInstalled) {
            hookWindowSetAttributes();
        }

        if (!updateViewLayoutInstalled) {
            hookWindowManagerGlobal();
        }

    }



    /**
     * 第一道防线：
     * Window.setAttributes()
     */
    private void hookWindowSetAttributes() {

        try {

            Method method =
                    Window.class.getDeclaredMethod(
                            "setAttributes",
                            WindowManager.LayoutParams.class
                    );


            hook(method)
                    .setId(HOOK_SET_ATTRIBUTES)
                    .intercept(chain -> {

                        Object result = chain.proceed();

                        resetBrightness(
                                chain.getArg(0)
                        );

                        return result;
                    });


            setAttributesInstalled = true;

            log("Window.setAttributes hooked");


        } catch (Throwable e) {

            logError(
                    "Failed hooking Window.setAttributes",
                    e
            );
        }
    }



    /**
     * 第二道防线：
     * WindowManagerGlobal.updateViewLayout()
     *
     * 用于处理部分应用绕过 Window.setAttributes
     * 直接更新窗口参数的情况。
     */
    private void hookWindowManagerGlobal() {

        try {

            Class<?> clazz =
                    Class.forName(
                            "android.view.WindowManagerGlobal"
                    );


            Method[] methods =
                    clazz.getDeclaredMethods();


            for (Method method : methods) {

                if ("updateViewLayout"
                        .equals(method.getName())) {


                    hook(method)
                            .setId(HOOK_UPDATE_VIEW_LAYOUT)
                            .intercept(chain -> {

                                resetBrightnessFromArgs(
                                        chain.getArgs()
                                );

                                return chain.proceed();

                            });

                    updateViewLayoutInstalled = true;

                    log("WindowManagerGlobal.updateViewLayout hooked");

                    break;
                }
            }


        } catch (Throwable e) {

            logError(
                    "Failed hooking WindowManagerGlobal",
                    e
            );

        }

    }




    private void resetBrightnessFromArgs(
            Object[] args) {

        if (args == null) {
            return;
        }


        for (Object arg : args) {

            resetBrightness(arg);

        }

    }




    private void resetBrightness(Object obj) {


        if (!(obj instanceof WindowManager.LayoutParams)) {
            return;
        }


        WindowManager.LayoutParams lp =
                (WindowManager.LayoutParams) obj;


        // 只处理主动提亮
        if (lp.screenBrightness > 0.0f) {

            lp.screenBrightness =
                    DEFAULT_BRIGHTNESS;

        }

    }




    private void log(String msg) {

        Log.i(TAG, msg);

    }



    private void logError(
            String msg,
            Throwable t) {

        Log.e(TAG, msg, t);

    }

}
