package com.gathin.tvhome;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Typeface;
import android.os.Build;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.InflateException;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

/**
 * The typeface behind one of the font_* strings in res/values/fonts.xml, for views built in code. The string
 * points at a bundled font, or, in locales Outfit can't draw (values-vi), names a system family (#833).
 *
 * <p>A theme can swap the UI font with "font" in its config.json (ui_font in config.xml): "outfit" (the
 * default), "manrope" (bundled, SIL OFL 1.1) or "system" (the TV's own sans-serif). Every font_* role keeps its
 * weight. Views built in code follow through {@link #get} and {@link #family}; layout XML through
 * {@link #install}, a LayoutInflater factory that is only installed while a non-default font is chosen, so the
 * default look and its inflation cost stay exactly as they were. A locale that falls back to a system family
 * keeps that fallback under every choice.
 */
final class UiFont {

    static final String OUTFIT = "outfit";
    static final String MANROPE = "manrope";
    static final String SYSTEM = "system";

    /** The theme's font, refreshed whenever Config builds a new configuration; null before the first load. */
    private static volatile String current;

    private UiFont() {}

    /** A known font name, or outfit (the default) for anything else, so a typo never breaks Home. */
    static String choice(String value) {
        if (value == null) return OUTFIT;
        String v = value.trim();
        if (MANROPE.equalsIgnoreCase(v)) return MANROPE;
        return SYSTEM.equalsIgnoreCase(v) ? SYSTEM : OUTFIT;
    }

    /** The system family standing in for a font_* role under "system", matched by the role's weight. */
    static String systemFamily(String role) {
        if (role == null) return "sans-serif";
        switch (role) {
            case "font_body":       // Outfit's default instance, weight 100
            case "font_extralight":
                return "sans-serif-thin";
            case "font_light":
                return "sans-serif-light";
            case "font_medium":
                return "sans-serif-medium";
            default:
                return "sans-serif";
        }
    }

    /** The font_* role a bundled Outfit font resource stands for, or null for any other font. */
    static String roleOfOutfit(String fontEntryName) {
        if (fontEntryName == null) return null;
        switch (fontEntryName) {
            case "outfit":
                return "font_body";
            case "outfit_extralight":
                return "font_extralight";
            case "outfit_light":
                return "font_light";
            case "outfit_regular":
                return "font_regular";
            case "outfit_medium":
                return "font_medium";
            default:
                return null;
        }
    }

    /** Called by Config for every configuration it builds. */
    static void remember(String choice) {
        current = choice(choice);
    }

    static String current(Context context) {
        String c = current;
        if (c == null) {
            Config.load(context); // remembers the theme's font
            c = current;
        }
        return c == null ? OUTFIT : c;
    }

    static Typeface get(Context context, int fontString) {
        Resources res = context.getResources();
        TypedValue value = new TypedValue();
        res.getValue(fontString, value, true);
        String name = String.valueOf(value.string);
        if (!name.startsWith("res/")) return Typeface.create(name, Typeface.NORMAL); // locale fallback
        Typeface themed = themed(context, res.getResourceEntryName(fontString));
        return themed != null ? themed : res.getFont(value.resourceId);
    }

    /**
     * For views that name a system family themselves ("sans-serif-medium"): that family under the default font,
     * or the theme's font for the given font_* role once a theme picks one.
     */
    static Typeface family(Context context, String family, int fontString) {
        if (OUTFIT.equals(current(context))) return Typeface.create(family, Typeface.NORMAL);
        return get(context, fontString);
    }

    private static Typeface themed(Context context, String role) {
        String choice = current(context);
        if (role == null || OUTFIT.equals(choice)) return null;
        if (SYSTEM.equals(choice)) return Typeface.create(systemFamily(role), Typeface.NORMAL);
        int id = manrope(role);
        return id == 0 ? null : context.getResources().getFont(id);
    }

    private static int manrope(String role) {
        switch (role) {
            case "font_body":       // Manrope's lightest weight is 200, the nearest to Outfit's 100
            case "font_extralight":
                return R.font.manrope_extralight;
            case "font_light":
                return R.font.manrope_light;
            case "font_regular":
                return R.font.manrope_regular;
            case "font_medium":
                return R.font.manrope_medium;
            default:
                return 0;
        }
    }

    /**
     * Lets layout XML follow the theme's font: each inflated view whose android:fontFamily (set directly or by its
     * style) is one of the Outfit roles gets the theme's font for that role. Installs nothing under the default
     * font. Needs Android 10 (LayoutInflater.createView with a context); older versions keep Outfit in layouts.
     */
    static void install(LayoutInflater inflater, Context context) {
        if (inflater == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
        if (OUTFIT.equals(current(context))) return;
        try {
            inflater.setFactory2(new Factory(inflater));
        } catch (IllegalStateException alreadySet) {
            // Another factory owns this inflater; its views keep the font from their XML.
        }
    }

    @androidx.annotation.RequiresApi(29) // install() only creates this factory on Android 10+.
    private static final class Factory implements LayoutInflater.Factory2 {
        /** The packages PhoneLayoutInflater tries for an unqualified tag. */
        private static final String[] PREFIXES = {"android.widget.", "android.view.", "android.webkit."};
        private static final int[] FONT_ATTR = {android.R.attr.fontFamily};

        private final LayoutInflater inflater;

        Factory(LayoutInflater inflater) {
            this.inflater = inflater;
        }

        @Override
        public View onCreateView(View parent, String name, Context context, AttributeSet attrs) {
            String role = roleOf(context, attrs);
            if (role == null) return null;
            Typeface face = themed(context, role);
            if (face == null) return null;
            View view = create(name, context, attrs);
            if (view instanceof TextView) ((TextView) view).setTypeface(face);
            return view; // null lets the inflater create the view the normal way
        }

        @Override
        public View onCreateView(String name, Context context, AttributeSet attrs) {
            return onCreateView(null, name, context, attrs);
        }

        /** The Outfit role behind the view's fontFamily; null when it has none or names anything else. */
        @android.annotation.SuppressLint("ResourceType") // FONT_ATTR is an explicit platform attribute array.
        private static String roleOf(Context context, AttributeSet attrs) {
            TypedArray a = context.obtainStyledAttributes(attrs, FONT_ATTR);
            try {
                TypedValue v = a.peekValue(0);
                if (v == null || v.resourceId == 0) return null;
                Resources res = context.getResources();
                if (!"font".equals(res.getResourceTypeName(v.resourceId))) return null;
                return roleOfOutfit(res.getResourceEntryName(v.resourceId));
            } catch (Resources.NotFoundException e) {
                return null;
            } finally {
                a.recycle();
            }
        }

        private View create(String name, Context context, AttributeSet attrs) {
            if (name.indexOf('.') >= 0) return tryCreate(name, null, context, attrs);
            for (String prefix : PREFIXES) {
                View view = tryCreate(name, prefix, context, attrs);
                if (view != null) return view;
            }
            return null;
        }

        private View tryCreate(String name, String prefix, Context context, AttributeSet attrs) {
            try {
                return inflater.createView(context, name, prefix, attrs);
            } catch (ClassNotFoundException | InflateException e) {
                return null;
            }
        }
    }
}
