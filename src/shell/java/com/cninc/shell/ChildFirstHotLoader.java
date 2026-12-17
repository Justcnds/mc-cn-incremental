package com.cninc.shell;

import java.net.URL;
import java.net.URLClassLoader;

public final class ChildFirstHotLoader extends URLClassLoader {
    public ChildFirstHotLoader(URL[] urls, ClassLoader parent) {
        super(urls, parent);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        synchronized (getClassLoadingLock(name)) {
            Class<?> c = findLoadedClass(name);
            if (c == null) {
                if (name.startsWith("com.cninc.hot.")) {
                    try {
                        c = findClass(name);
                    } catch (ClassNotFoundException ignored) {}
                }
                if (c == null) {
                    c = super.loadClass(name, false);
                }
            }
            if (resolve) resolveClass(c);
            return c;
        }
    }
}
