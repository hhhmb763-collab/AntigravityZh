package com.ggmanovo.antigravityzh;

import android.content.res.Configuration;
import android.content.res.Resources;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

/**
 * Replaces selected string lookups in the target process. The module never edits the target APK;
 * every replacement is resolved at runtime from the target's resource id to its resource name.
 */
final class ResourceLocalizer {
    static final String TARGET_PACKAGE = "com.google.android.apps.antigravity";

    private static final String TAG = "AntigravityZh";
    private static final String NO_STRING = "\u0000__ANTIGRAVITY_ZH_NO_STRING__";
    private static final String[] NO_ARRAY = new String[0];

    private static final ConcurrentHashMap<Integer, String> STRING_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, String[]> PLURAL_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, String[]> ARRAY_CACHE = new ConcurrentHashMap<>();

    private ResourceLocalizer() {}

    static void install(XposedModule module) {
        hook(module, "getString", new Class<?>[]{int.class}, chain -> {
            final Resources resources = (Resources) chain.getThisObject();
            final String zh = translatedString(resources, argInt(chain, 0));
            return zh != null ? zh : chain.proceed();
        });

        hook(module, "getString", new Class<?>[]{int.class, Object[].class}, chain -> {
            final Resources resources = (Resources) chain.getThisObject();
            final String zh = translatedString(resources, argInt(chain, 0));
            if (zh != null) {
                final Object[] args = (Object[]) chain.getArg(1);
                final String formatted = format(resources, zh, args == null ? new Object[0] : args);
                if (formatted != null) {
                    return formatted;
                }
            }
            return chain.proceed();
        });

        hook(module, "getText", new Class<?>[]{int.class}, chain -> {
            final Resources resources = (Resources) chain.getThisObject();
            final String zh = translatedString(resources, argInt(chain, 0));
            return zh != null ? zh : chain.proceed();
        });

        hook(module, "getText", new Class<?>[]{int.class, CharSequence.class}, chain -> {
            final Resources resources = (Resources) chain.getThisObject();
            final String zh = translatedString(resources, argInt(chain, 0));
            return zh != null ? zh : chain.proceed();
        });

        hook(module, "getQuantityString", new Class<?>[]{int.class, int.class}, chain -> {
            final Resources resources = (Resources) chain.getThisObject();
            final String[] forms = translatedPlural(resources, argInt(chain, 0));
            return forms != null ? selectPlural(forms, argInt(chain, 1)) : chain.proceed();
        });

        hook(module, "getQuantityString", new Class<?>[]{int.class, int.class, Object[].class}, chain -> {
            final Resources resources = (Resources) chain.getThisObject();
            final String[] forms = translatedPlural(resources, argInt(chain, 0));
            if (forms != null) {
                final String template = selectPlural(forms, argInt(chain, 1));
                final Object[] args = (Object[]) chain.getArg(2);
                final String formatted = format(resources, template, args == null ? new Object[0] : args);
                if (formatted != null) {
                    return formatted;
                }
            }
            return chain.proceed();
        });

        hook(module, "getQuantityText", new Class<?>[]{int.class, int.class}, chain -> {
            final Resources resources = (Resources) chain.getThisObject();
            final String[] forms = translatedPlural(resources, argInt(chain, 0));
            return forms != null ? selectPlural(forms, argInt(chain, 1)) : chain.proceed();
        });

        hook(module, "getStringArray", new Class<?>[]{int.class}, chain -> {
            final Resources resources = (Resources) chain.getThisObject();
            final String[] values = translatedArray(resources, argInt(chain, 0));
            return values != null ? values.clone() : chain.proceed();
        });

        module.log(Log.INFO, TAG, "hooks installed: strings=" + ZhStrings.COUNT
                + ", plurals=" + ZhPlurals.COUNT + ", arrays=" + ZhArrays.ALL.size());
    }

    private static void hook(XposedModule module, String name, Class<?>[] params,
                             XposedInterface.Hooker hooker) {
        try {
            final Method method = Resources.class.getDeclaredMethod(name, params);
            final StringBuilder id = new StringBuilder("antigravityzh.").append(name);
            for (Class<?> param : params) {
                id.append('.').append(param.getSimpleName());
            }
            module.hook(method)
                    .setPriority(XposedInterface.PRIORITY_DEFAULT)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .setId(id.toString())
                    .intercept(hooker);
            module.log(Log.DEBUG, TAG, "hooked Resources." + name + " (" + params.length + " args)");
        } catch (Throwable t) {
            module.log(Log.ERROR, TAG, "failed to hook Resources." + name, t);
        }
    }

    private static int argInt(XposedInterface.Chain chain, int index) {
        return ((Number) chain.getArg(index)).intValue();
    }

    private static String translatedString(Resources resources, int id) {
        final String cached = STRING_CACHE.get(id);
        if (cached != null) {
            return NO_STRING.equals(cached) ? null : cached;
        }

        String value = null;
        try {
            if (!TARGET_PACKAGE.equals(resources.getResourcePackageName(id))) {
                return null;
            }
            final String name = resourceName(resources, id, "string");
            if (name != null) {
                value = ZhStrings.ALL.get(name);
            }
        } catch (Resources.NotFoundException ignored) {
            // The id is not a resource in this Resources instance.
        } catch (RuntimeException ignored) {
            // Keep the original value if the resource table cannot be inspected.
        }

        STRING_CACHE.put(id, value == null ? NO_STRING : value);
        return value;
    }

    private static String[] translatedPlural(Resources resources, int id) {
        final String[] cached = PLURAL_CACHE.get(id);
        if (cached != null) {
            return cached == NO_ARRAY ? null : cached;
        }

        String[] value = null;
        try {
            if (!TARGET_PACKAGE.equals(resources.getResourcePackageName(id))) {
                return null;
            }
            final String name = resourceName(resources, id, "plurals");
            if (name != null) {
                value = ZhPlurals.ALL.get(name);
            }
        } catch (Resources.NotFoundException ignored) {
            // Fall through and keep the original plural.
        } catch (RuntimeException ignored) {
            // Fall through and keep the original plural.
        }

        PLURAL_CACHE.put(id, value == null ? NO_ARRAY : value);
        return value;
    }

    private static String[] translatedArray(Resources resources, int id) {
        final String[] cached = ARRAY_CACHE.get(id);
        if (cached != null) {
            return cached == NO_ARRAY ? null : cached;
        }

        String[] value = null;
        try {
            if (!TARGET_PACKAGE.equals(resources.getResourcePackageName(id))) {
                return null;
            }
            final String name = resourceName(resources, id, "array");
            if (name != null) {
                value = ZhArrays.ALL.get(name);
            }
        } catch (Resources.NotFoundException ignored) {
            // Fall through and keep the original array.
        } catch (RuntimeException ignored) {
            // Fall through and keep the original array.
        }

        ARRAY_CACHE.put(id, value == null ? NO_ARRAY : value);
        return value;
    }

    private static String resourceName(Resources resources, int id, String expectedType) {
        final String fullName = resources.getResourceName(id);
        final int slash = fullName.indexOf('/');
        final int colon = fullName.lastIndexOf(':', slash);
        if (slash < 0 || colon < 0) {
            return null;
        }
        final String type = fullName.substring(colon + 1, slash);
        return expectedType.equals(type) ? fullName.substring(slash + 1) : null;
    }

    private static String selectPlural(String[] forms, int quantity) {
        return forms[quantity == 1 ? 0 : 1];
    }

    private static String format(Resources resources, String pattern, Object[] args) {
        try {
            return String.format(localeOf(resources), pattern, args);
        } catch (RuntimeException ignored) {
            // A formatting mismatch must never break the host application. Fall back to the original.
            return null;
        }
    }

    private static Locale localeOf(Resources resources) {
        try {
            final Configuration configuration = resources.getConfiguration();
            if (configuration != null && configuration.getLocales() != null
                    && !configuration.getLocales().isEmpty()) {
                return configuration.getLocales().get(0);
            }
        } catch (RuntimeException ignored) {
            // Use the process default below.
        }
        return Locale.getDefault();
    }
}
