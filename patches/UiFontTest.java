package com.gathin.tvhome;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The theme "font" option (UiFont): name parsing, role mapping, and that every font_* role has a swap. */
public class UiFontTest {

    @Test
    public void unknownOrMissingFontNamesFallBackToOutfit() {
        assertEquals(UiFont.OUTFIT, UiFont.choice(null));
        assertEquals(UiFont.OUTFIT, UiFont.choice(""));
        assertEquals(UiFont.OUTFIT, UiFont.choice("Outfit"));
        assertEquals(UiFont.OUTFIT, UiFont.choice("comic sans"));
        assertEquals(UiFont.MANROPE, UiFont.choice(" Manrope "));
        assertEquals(UiFont.MANROPE, UiFont.choice("MANROPE"));
        assertEquals(UiFont.SYSTEM, UiFont.choice("system"));
    }

    @Test
    public void systemFamilyKeepsEachRolesWeight() {
        assertEquals("sans-serif-thin", UiFont.systemFamily("font_body"));
        assertEquals("sans-serif-thin", UiFont.systemFamily("font_extralight"));
        assertEquals("sans-serif-light", UiFont.systemFamily("font_light"));
        assertEquals("sans-serif", UiFont.systemFamily("font_regular"));
        assertEquals("sans-serif-medium", UiFont.systemFamily("font_medium"));
        assertEquals("sans-serif", UiFont.systemFamily(null));
    }

    @Test
    public void outfitFontsMapToTheirRoles() {
        assertEquals("font_body", UiFont.roleOfOutfit("outfit"));
        assertEquals("font_extralight", UiFont.roleOfOutfit("outfit_extralight"));
        assertEquals("font_light", UiFont.roleOfOutfit("outfit_light"));
        assertEquals("font_regular", UiFont.roleOfOutfit("outfit_regular"));
        assertEquals("font_medium", UiFont.roleOfOutfit("outfit_medium"));
        assertNull(UiFont.roleOfOutfit("manrope_medium"));
        assertNull(UiFont.roleOfOutfit(null));
    }

    /** Every font_* role in fonts.xml names an Outfit font UiFont knows, and Manrope ships that role's weight. */
    @Test
    public void everyFontRoleCanBeSwapped() throws Exception {
        File res = new File("src/main/res");
        if (!res.isDirectory()) res = new File("app/src/main/res");
        String fonts = new String(Files.readAllBytes(new File(res, "values/fonts.xml").toPath()), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("<string name=\"(font_\\w+)\"[^>]*>@font/(\\w+)</string>").matcher(fonts);
        int roles = 0;
        while (m.find()) {
            roles++;
            String role = UiFont.roleOfOutfit(m.group(2));
            assertNotNull("UiFont does not know " + m.group(2), role);
            assertEquals(m.group(1), role);
        }
        assertEquals("font_* roles in values/fonts.xml", 5, roles);
        for (String weight : new String[]{"extralight", "light", "regular", "medium"}) {
            assertTrue("missing res/font/manrope_" + weight + ".xml", new File(res, "font/manrope_" + weight + ".xml").isFile());
        }
        assertTrue(new File(res, "font/manrope.ttf").isFile());
    }
}
