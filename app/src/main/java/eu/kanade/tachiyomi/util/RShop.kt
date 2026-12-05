package eu.kanade.tachiyomi.util

import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import java.time.LocalDate

/**
 * R: the shop. Prices are in blue STARS (1 per 1000 XP, [RDragonLevel.starBalance]); spending adds to `rGoldSpent`, XP and level never drop. 1000 stars become a gold coin.
 * Kinds: consumables (booster, combo shield, chest re-roll), a stackable pack (+5 favourite slots, max 3), and cosmetics
 * (profile frame, title, reader counter theme) that are bought once and then equipped / unequipped.
 */
object RShop {
    enum class Group(val label: String) {
        BOOST("⚡ مساعدات"),
        FRAME("🖼️ إطارات الملف الشخصي"),
        COBRA("🐍 اكسسوارات الكوبرا"),
        TITLE("🏷️ ألقاب"),
        COUNTER("🪙 ثيمات عداد القراءة"),
    }

    data class Item(val id: String, val group: Group, val name: String, val desc: String, val price: Long, val color: Int = 0, val pic: String = "", val gold: Boolean = false)

    val items = listOf(
        Item("boost", Group.BOOST, "مضاعف XP ساعة", "بيروح الشنطة. فعّله من كارت نهاية الفصل (اضغط على التنين) وكل XP في الساعة بعدها يتضاعف ×2.", 3),
        Item("shield", Group.BOOST, "حماية الكومبو", "بتروح الشنطة. فعّلها من كارت نهاية الفصل (اضغط على التنين) ولو سبت القراية أكتر من 30 دقيقة، الكومبو مش بيتصفّر مرة واحدة. ومن غيرها الكومبو آخره ×30، ولما تفعّلها بيكمّل يتضاعف لحد ×100 وبعدها بيقف.", 5),
        Item("reroll", Group.BOOST, "فتح الصندوق تاني", "لو فتحت صندوق النهارده، تقدر تفتحه مرة كمان (نفس اليوم).", 4),
        Item("fav", Group.BOOST, "+5 خانات مفضلة", "تزود خانات المانجا المفضلة 5 (لحد 3 مرات).", 10),
        Item("frame_gold", Group.FRAME, "إطار ذهبي", "إطار ذهبي حوالين بطاقة المستوى.", 8, 0xFFFFC53D.toInt()),
        Item("frame_violet", Group.FRAME, "إطار بنفسجي", "إطار بنفسجي حوالين بطاقة المستوى.", 8, 0xFFB388FF.toInt()),
        Item("frame_ruby", Group.FRAME, "إطار ياقوتي", "إطار أحمر حوالين بطاقة المستوى.", 8, 0xFFFF5252.toInt()),
        Item("cobra_viking", Group.COBRA, "خوذة فايكنج", "الكوبرا بتلبس خوذة فايكنج.", 10, pic = "r_cobra_acc_viking"),
        Item("cobra_detective", Group.COBRA, "قبعة المحقق", "الكوبرا بتلبس قبعة شيرلوك.", 10, pic = "r_cobra_acc_detective"),
        Item("cobra_monocle", Group.COBRA, "مونوكل", "نظارة أحادية بسلسلة.", 10, pic = "r_cobra_acc_monocle"),
        Item("cobra_fedora", Group.COBRA, "قبعة فيدورا", "قبعة سودا أنيقة.", 10, pic = "r_cobra_acc_fedora"),
        Item("cobra_cape", Group.COBRA, "كاب أحمر", "كاب البطل الأحمر.", 10, pic = "r_cobra_acc_cape"),
        Item("cobra_propeller", Group.COBRA, "طاقية المروحة", "طاقية ملونة بمروحة.", 10, pic = "r_cobra_acc_propeller"),
        Item("cobra_pearls", Group.COBRA, "عقد لؤلؤ", "عقد لؤلؤ حوالين الرقبة.", 10, pic = "r_cobra_acc_pearls"),
        Item("cobra_pirate", Group.COBRA, "قبعة قرصان", "قبعة قرصان بجمجمة.", 12, pic = "r_cobra_acc_pirate"),
        Item("cobra_sunglasses", Group.COBRA, "نضارة شمس", "نضارة شمس سودا.", 10, pic = "r_cobra_acc_sunglasses"),
        Item("cobra_jester", Group.COBRA, "قبعة المهرج", "قبعة مهرج ملونة بجراس.", 12, pic = "r_cobra_acc_jester"),
        Item("cobra_vr", Group.COBRA, "نضارة VR", "نضارة واقع افتراضي.", 15, pic = "r_cobra_acc_vr"),
        Item("cobra_bowtie", Group.COBRA, "ببيونة صفرا", "ببيونة صفرا على الرقبة.", 8, pic = "r_cobra_acc_bowtie"),
        Item("cobra_cap", Group.COBRA, "طاقية بيضا", "طاقية صلاة بيضا على راس الكوبرا.", 8, pic = "r_cobra_acc_cap"),
        Item("cobra_beads", Group.COBRA, "سبحة", "سبحة خشب حوالين رقبة الكوبرا.", 8, pic = "r_cobra_acc_beads"),
        // owner 5 Dec: PREMIUM items, priced in GOLD coins (made from 1000 stars each)
        Item("cobra_g_crown", Group.COBRA, "تاج ذهبي ملكي", "تاج ذهب بجواهر حمرا.", 3, pic = "r_cobra_acc_crown", gold = true),
        Item("cobra_g_dragonhorn", Group.COBRA, "قرون التنين الذهب", "غطا راس بقرون تنين ذهب.", 3, pic = "r_cobra_acc_dragonhorn", gold = true),
        Item("cobra_g_wizard", Group.COBRA, "قبعة الساحر", "قبعة ساحر أخضر وذهبي.", 3, pic = "r_cobra_acc_wizard", gold = true),
        Item("cobra_g_kabuto", Group.COBRA, "خوذة الساموراي", "خوذة ساموراي بتاج ذهب.", 3, pic = "r_cobra_acc_kabuto", gold = true),
        Item("cobra_g_halo", Group.COBRA, "هالة الملاك", "حلقة ذهب فوق الراس.", 3, pic = "r_cobra_acc_halo", gold = true),
        Item("cobra_g_wings", Group.COBRA, "جناحات ذهبية", "جناحين تنين ذهب على الضهر.", 3, pic = "r_cobra_acc_wings", gold = true),
        Item("cobra_g_royalcape", Group.COBRA, "كاب ملكي", "كاب أحمر بحواف ذهب.", 3, pic = "r_cobra_acc_royalcape", gold = true),
        Item("cobra_g_monocle", Group.COBRA, "مونوكل ذهب", "مونوكل بإطار ذهب وسلسلة.", 3, pic = "r_cobra_acc_gmonocle", gold = true),
        Item("cobra_g_necklace", Group.COBRA, "عقد النجمة", "عقد ذهب بنجمة زرقا.", 3, pic = "r_cobra_acc_necklace", gold = true),
        Item("cobra_g_shoulders", Group.COBRA, "دروع الكتف", "دروع كتف ذهب.", 3, pic = "r_cobra_acc_shoulders", gold = true),
        Item("cobra_g_glasses", Group.COBRA, "نضارة ذهب", "نضارة مدورة بإطار ذهب.", 3, pic = "r_cobra_acc_goldglasses", gold = true),
        Item("cobra_g_pharaoh", Group.COBRA, "تاج الفرعون", "غطا راس فرعوني ذهب وأزرق.", 3, pic = "r_cobra_acc_pharaoh", gold = true),
        Item("ctr_pic_gold", Group.COUNTER, "عداد ذهبي مرصّع", "إطار ذهب بجواهر لعداد الـXP.", 3, color = 0xFFFFC53D.toInt(), pic = "r_ctrf_gold", gold = true),
        Item("ctr_pic_violet", Group.COUNTER, "عداد بنفسجي بالنجوم", "إطار بنفسجي بنجوم لعداد الـXP.", 3, color = 0xFFB388FF.toInt(), pic = "r_ctrf_violet", gold = true),
        Item("ctr_pic_ruby", Group.COUNTER, "عداد أحمر ملكي", "إطار أحمر بحواف ذهب لعداد الـXP.", 3, color = 0xFFE53935.toInt(), pic = "r_ctrf_ruby", gold = true),
        Item("ctr_pic_blue", Group.COUNTER, "عداد التنين الأزرق", "إطار أزرق برأس تنين ذهب لعداد الـXP.", 3, color = 0xFF3F7FD6.toInt(), pic = "r_ctrf_blue", gold = true),
        Item("title_night", Group.TITLE, "قارئ الليل", "لقب يظهر تحت المستوى.", 6),
        Item("title_hunter", Group.TITLE, "صائد الشباتر", "لقب يظهر تحت المستوى.", 6),
        Item("title_legend", Group.TITLE, "تنين الأسطورة", "لقب يظهر تحت المستوى.", 6),
        Item("ctr_gold", Group.COUNTER, "عداد ذهبي", "إطار ذهبي لعداد الـ XP وقت القراءة.", 5, 0xFFFFC53D.toInt()),
        Item("ctr_violet", Group.COUNTER, "عداد بنفسجي", "إطار بنفسجي لعداد الـ XP وقت القراءة.", 5, 0xFFB388FF.toInt()),
        Item("ctr_ruby", Group.COUNTER, "عداد ياقوتي", "إطار أحمر لعداد الـ XP وقت القراءة.", 5, 0xFFFF5252.toInt()),
    )

    const val MAX_FAV_PACKS = 3

    fun item(id: String) = items.firstOrNull { it.id == id }

    fun balance(prefs: PreferencesHelper) = RDragonLevel.goldBalance(prefs)

    /** The balance an item is paid from: gold coins for premium items, stars for the rest. */
    fun balanceFor(prefs: PreferencesHelper, it: Item) = if (it.gold) RDragonLevel.goldCoinBalance(prefs) else balance(prefs)

    /** Equipped item of a group (counter themes use it for the picture frame). */
    fun equippedItem(prefs: PreferencesHelper, g: Group): Item? = item(equipPref(prefs, g).get())

    fun owned(prefs: PreferencesHelper, id: String) = id in prefs.rShopOwned().get()

    private fun equipPref(prefs: PreferencesHelper, g: Group) = when (g) {
        Group.FRAME -> prefs.rShopFrame()
        Group.TITLE -> prefs.rShopTitle()
        Group.COBRA -> prefs.rShopCobra()
        else -> prefs.rShopCounter()
    }

    fun equipped(prefs: PreferencesHelper, id: String): Boolean {
        val it = item(id) ?: return false
        if (it.group == Group.COBRA) return id in prefs.rShopCobra().get().split(',') // owner 1 Dec: hat + glasses + neck item at the same time
        return it.group != Group.BOOST && equipPref(prefs, it.group).get() == id
    }

    /** Equipped item's colour for a group (0 = none). */
    fun equippedColor(prefs: PreferencesHelper, g: Group): Int = item(equipPref(prefs, g).get())?.color ?: 0

    /** Drawable name of the equipped cobra outfit picture ("" = none). */
    fun equippedCobraPic(prefs: PreferencesHelper): String = item(prefs.rShopCobra().get())?.pic ?: ""

    fun equippedTitle(prefs: PreferencesHelper): String = item(prefs.rShopTitle().get())?.name ?: ""

    /** Switch a bought booster on (1 hour, stacks on a running one). False when the bag is empty. */
    fun activateBoost(prefs: PreferencesHelper): Boolean {
        if (prefs.rBoostStock().get() <= 0) return false
        prefs.rBoostStock().set(prefs.rBoostStock().get() - 1)
        prefs.rBoostUntil().set(maxOf(System.currentTimeMillis(), prefs.rBoostUntil().get()) + 60 * 60 * 1000L)
        return true
    }

    /** Switch a bought combo protection on. False when the bag is empty or one is already on. */
    fun armShield(prefs: PreferencesHelper): Boolean {
        if (prefs.rComboShields().get() <= 0 || prefs.rShieldArmed().get()) return false
        prefs.rShieldArmed().set(true)
        return true
    }

    fun boostLeftMs(prefs: PreferencesHelper) = (prefs.rBoostUntil().get() - System.currentTimeMillis()).coerceAtLeast(0L)

    /** Buys [it]. Returns a message for the toast (null = nothing to say). */
    fun buy(prefs: PreferencesHelper, it: Item): String {
        if (it.group != Group.BOOST && owned(prefs, it.id)) return "عندك ده بالفعل"
        if (it.id == "fav" && prefs.rExtraFav().get() >= MAX_FAV_PACKS) return "وصلت للحد الأقصى"
        if (it.id == "reroll" && RChest.available(prefs)) return "صندوق النهارده لسه مقفول، افتحه الأول"
        if (balanceFor(prefs, it) < it.price) return if (it.gold) "عملاتك الذهبية مش كفاية (محتاج ${it.price})" else "نجومك مش كفاية (محتاج ${it.price})"
        if (it.gold) prefs.rGoldCoinsSpent().set(prefs.rGoldCoinsSpent().get() + it.price)
        else prefs.rGoldSpent().set(prefs.rGoldSpent().get() + it.price)
        when (it.id) {
            "boost" -> prefs.rBoostStock().set(prefs.rBoostStock().get() + 1) // goes to the bag; switched on from the chapter card (tap the dragon)
            "shield" -> prefs.rComboShields().set(prefs.rComboShields().get() + 1)
            "reroll" -> {
                val day = RChest.cycleDay(prefs)
                prefs.rChestDay().set(LocalDate.now().minusDays(1).toString())
                prefs.rChestStreak().set((day - 1).coerceAtLeast(0))
            }
            "fav" -> prefs.rExtraFav().set(prefs.rExtraFav().get() + 1)
            else -> {
                prefs.rShopOwned().set(prefs.rShopOwned().get() + it.id)
                equipPref(prefs, it.group).set(it.id)
            }
        }
        return "تم الشراء ✅"
    }

    /** Equip / unequip an owned cosmetic. */
    fun toggleEquip(prefs: PreferencesHelper, it: Item) {
        if (it.group == Group.BOOST || !owned(prefs, it.id)) return
        val p = equipPref(prefs, it.group)
        if (it.group == Group.COBRA) {
            // one item per slot (hat / eyes / neck / cape): equipping a new one replaces the one in the same slot, tapping it again takes it off
            val cur = p.get().split(',').filter { c -> c.isNotBlank() }.toMutableList()
            if (it.id in cur) cur.remove(it.id) else {
                val slot = RAccessories.SPECS[it.id]?.slot
                if (slot != null) cur.removeAll { c -> RAccessories.SPECS[c]?.slot == slot }
                cur.add(it.id)
            }
            p.set(cur.joinToString(","))
            RAccessories.clear()
            return
        }
        p.set(if (p.get() == it.id) "" else it.id)
    }
}
