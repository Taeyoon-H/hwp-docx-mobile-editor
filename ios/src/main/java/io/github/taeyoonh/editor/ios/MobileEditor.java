package io.github.taeyoonh.editor.ios;

import org.robovm.apple.foundation.NSAutoreleasePool;
import org.robovm.apple.uikit.*;
import org.robovm.objc.annotation.CustomClass;

public class MobileEditor extends UIApplicationDelegateAdapter {
    @CustomClass(value="MobileEditorScene", preload=true)
    public static class Scene extends UIWindowSceneDelegateAdapter {
        private UIWindow window;
        @Override public void willConnect(UIScene scene, UISceneSession session, UISceneConnectionOptions options) {
            window=new UIWindow((UIWindowScene)scene);
            window.setRootViewController(new UINavigationController(new LibraryController()));
            window.makeKeyAndVisible();
        }
    }
    public static void main(String[] args) {
        try (NSAutoreleasePool pool=new NSAutoreleasePool()) {
            UIApplication.main(args,null,MobileEditor.class);
        }
    }
}
