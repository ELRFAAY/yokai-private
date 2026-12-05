package eu.kanade.tachiyomi.ui.main

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.util.storage.getUriCompat
import eu.kanade.tachiyomi.util.system.setThemeByPref
import uy.kohesive.injekt.injectLazy
import yokai.presentation.theme.YokaiTheme
import java.io.File

/**
 * R (owner 1 Dec): the in-app "What's new" list (opened from the update sheet and from About, instead of the GitHub page).
 * Every new thing of the build has a mark the owner taps: ⬜ not tried -> ✅ works -> ❌ does not work. The share button at the top
 * writes the list with the marks to a text file and shares it, so he can send it back.
 */
class RWhatsNewActivity : AppCompatActivity() {
    private val preferences: PreferencesHelper by injectLazy()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setThemeByPref(preferences)
        val sp = getSharedPreferences("r_whatsnew", Context.MODE_PRIVATE)
        setContent {
            val marks = remember { mutableStateMapOf<String, Int>().apply { RWhatsNew.items.forEach { put(it.id, sp.getInt(it.id, 0)) } } }
            val notes = remember { mutableStateMapOf<String, String>().apply { RWhatsNew.items.forEach { put(it.id, sp.getString("note_" + it.id, "") ?: "") } } }
            var noteFor by remember { mutableStateOf<RWhatsNew.Item?>(null) }
            YokaiTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("←", fontSize = 26.sp, modifier = Modifier.clickable { finish() }.padding(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("الجديد في التحديث", style = MaterialTheme.typography.titleLarge)
                                Text("النسخة ${BuildConfig.VERSION_NAME} · اضغط على العلامة: ⬜ ← ✅ ← ❌", style = MaterialTheme.typography.bodySmall)
                            }
                            Text("📤", fontSize = 24.sp, modifier = Modifier.clickable { share(marks) }.padding(12.dp))
                        }
                        HorizontalDivider()
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            val newOnes = RWhatsNew.items.filter { !it.old }
                            val oldOnes = RWhatsNew.items.filter { it.old }
                            item(key = "h_new") { SectionHeader("جديد لسه ما اتجرّبش: اضغط ✅ لو اشتغل أو ❌ لو لا") }
                            items(newOnes, key = { it.id }) { item ->
                                val m = marks[item.id] ?: 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val next = (m + 1) % 3
                                            marks[item.id] = next
                                            sp.edit().putInt(item.id, next).apply()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(RWhatsNew.mark(m), fontSize = 26.sp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Spacer(Modifier.height(2.dp))
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        val note = notes[item.id].orEmpty()
                                        if (note.isNotBlank()) Text("📝 $note", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFC107))
                                    }
                                    Text("📝", fontSize = 22.sp, modifier = Modifier.clickable { noteFor = item }.padding(8.dp))
                                }
                                HorizontalDivider(color = Color.Gray.copy(alpha = 0.2f))
                            }
                            item(key = "h_old") { SectionHeader("قديم اتجرّب قبل كده: اتصلّح ولا لسه؟ (✅ اتصلّح · ❌ لسه فيه مشكلة)") }
                            items(oldOnes, key = { it.id }) { item ->
                                val m = marks[item.id] ?: 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val next = (m + 1) % 3
                                            marks[item.id] = next
                                            sp.edit().putInt(item.id, next).apply()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(RWhatsNew.mark(m), fontSize = 26.sp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Spacer(Modifier.height(2.dp))
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        val note = notes[item.id].orEmpty()
                                        if (note.isNotBlank()) Text("📝 $note", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFC107))
                                    }
                                    Text("📝", fontSize = 22.sp, modifier = Modifier.clickable { noteFor = item }.padding(8.dp))
                                }
                                HorizontalDivider(color = Color.Gray.copy(alpha = 0.2f))
                            }
                        }
                    }
                    noteFor?.let { target ->
                        var text by remember(target.id) { mutableStateOf(notes[target.id].orEmpty()) }
                        AlertDialog(
                            onDismissRequest = { noteFor = null },
                            title = { Text(target.title) },
                            text = { OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("ملاحظتك") }, modifier = Modifier.fillMaxWidth()) },
                            confirmButton = {
                                TextButton(onClick = {
                                    notes[target.id] = text
                                    sp.edit().putString("note_" + target.id, text).apply()
                                    noteFor = null
                                }) { Text("حفظ") }
                            },
                            dismissButton = { TextButton(onClick = { noteFor = null }) { Text("إلغاء") } },
                        )
                    }
                }
            }
        }
    }

    private fun notesNow(): Map<String, String> {
        val sp = getSharedPreferences("r_whatsnew", Context.MODE_PRIVATE)
        return RWhatsNew.items.associate { it.id to (sp.getString("note_" + it.id, "") ?: "") }
    }

    /** Writes the list with the marks to a text file and shares it. */
    private fun share(marks: Map<String, Int>) {
        runCatching {
            val file = File(cacheDir, "yokai_whatsnew_${BuildConfig.VERSION_NAME}.txt")
            file.writeText(RWhatsNew.report(BuildConfig.VERSION_NAME, marks, notesNow()))
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, file.getUriCompat(this@RWhatsNewActivity))
                putExtra(Intent.EXTRA_SUBJECT, "Yokai R - الجديد ${BuildConfig.VERSION_NAME}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, "ابعت التقرير"))
        }
    }

    companion object {
        fun open(context: Context) {
            context.startActivity(Intent(context, RWhatsNewActivity::class.java))
        }
    }
}

@androidx.compose.runtime.Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

/** The things added since the last tested build. Add a line for every new feature; the marks are kept per id. */
object RWhatsNew {
    data class Item(val id: String, val title: String, val detail: String, val old: Boolean = false)

    val items = listOf(
        Item("dragon_size_fix", "حجم التنين في الرئيسية", "كان كبير وراسه بتتقص تحت شريط الحالة. دلوقتي الحجم متظبط والراس كاملة.", false),
        Item("friday_outfit", "لبس الجمعة من غير سبح", "يوم الجمعة التنين بيفضل لابس لبس الجمعة الجديد في كل الحالات (كلام، رمش، إمساك، طيران) من غير ما يرجع أخضر ويرمش بشكل تاني.", false),
        Item("gold_shop", "الشوب بالعملة الذهبية", "12 إكسسوار فاخر للتنين (تاج، قرون، قبعة ساحر، خوذة ساموراي، هالة، جناحات، كاب ملكي، مونوكل، عقد النجمة، دروع كتف، نضارة، تاج فرعون) و4 إطارات لعداد الـXP، كلهم بالعملة الذهبية (3 لكل واحد). الإكسسوار بيتلبس على التنين الصغير في كل الأماكن. أوضاع الشكل والمكان اتقاسوا بالقياس، فلو حاجة مش متظبطة قولّي.", false),
        Item("counter_mini", "تصغير عداد الـXP", "في القارئ اضغط على عداد الـXP يتحول لنقطة صغيرة بلونه من غير أرقام، واضغط على النقطة يرجع. بيفتكر اختيارك.", false),
        Item("pdf_banners", "كل البانرات في الـPDF", "تصدير الـPDF بيحط كل البانرات كاملة بشكلها الحقيقي (الأول فوق والباقي تحت الاسم) من غير ما يتقص منهم حاجة. وكمان شلنا إذن تعديل إعدادات النظام (سطوع الموبايل كله) بسبب حظر جوجل بلاي بروتكت.", false),
        Item("hammer_silent", "وضع المطرقة صامت", "وانت في وضع المطرقة: مفيش أي صوت (XP ولا التنين ولا الحقيبة)، ومفيش عداد XP وانت بتقرا. التنين بيظهر بين الفصول بس، ولو اتكلم بيتكلم من غير صوت.", false),
        Item("star_gold", "النجمة الزرقاء والعملة الذهبية", "النجمة الزرقاء بقت العملة (واحدة لكل 1000 XP) وبتتصرف في الشوب. كل 1000 نجمة بتتحول لعملة ذهبية وبتطلع من رصيد النجوم، فرقم النجوم عمره ما بيعدّي 999. الـXP والمستوى مبيتخصموش. شكل الرقمين في كارت المستوى وعداد القراءة والشوب. مفيش حاجة في الشوب بالعملة الذهبية لسه.", false),
        Item("shield_cap100", "سقف الدرع ×100", "الدرع كان بيخلي الكومبو يتضاعف من غير حد (وصّل الـXP لأرقام خرافية في جلسة واحدة). دلوقتي الدرع بيشيل سقف ×30 بس لحد ×100 وبعدها الكومبو بيقف عنده. الـXP اللي اتضخّم قبل كده لسه ما اتصلحش.", false),
        Item("info_banners", "أكتر من بانر في ⓘ", "في شاشة المعلومات تقدر تضيف أكتر من بانر (من ⋮ ← إضافة بانر، وتختار كذا صورة). بتسحب بينهم، وكل بانر بيظهر كامل بشكله الحقيقي من غير قص (لو طويل قوي بيصغر ليتحط كله في نص الشاشة). إزالة البانر بتشيل اللي ظاهر. تصدير PDF بياخد أول بانر بس.", false),
        Item("hang_fall", "التنين بيقع لما تشده", "في القارئ: لما تشد التنين المعلّق لتحت بيقع لآخر الشاشة وينزل على الأرض، وكل مرة بيعمل حاجة مختلفة (يتكوّم ويتهز، ينفض نفسه، يعمل نفسه ميت، أو دخان نينجا ويختفي) ويقول جملة مختلفة من 5. مفيش صوت للدخان لسه.", false),
        Item("dragon_fixed_size", "حجم التنين ثابت", "التنين الصغير بقى بحجم واحد ثابت في كل حالاته وكل الشاشات (الرئيسية، القارئ، الملابس، لبس الجمعة) وهو الحجم اللي كان في الرئيسية. اتشال إعداد الحجم ومعامل المستوى.", false),
        Item("chapter_dhikr", "ذكر بين الفصول", "«سبحان الله وبحمده سبحان الله العظيم» بتظهر بين كل فصل والتاني. تتقفل من إعدادات R.", false),
        Item("link_colors", "ألوان خيوط أكتر وفلتر الألوان", "في لوحة التحقيق: ألوان خيوط جديدة كتير (شريط الألوان بيتحرك بالعرض، وزرار 🎨 بيخفيه ويظهره). وزرار الفلتر: اختار لون وباقي الخيوط يبهت، أو خليهم ظاهرين واللون المختار يبرز. الخيوط المربوطة بنفس دبابيس اللون المختار بتفضل باينة خافتة.", false),
        Item("acc_overlay", "الإكسسوارات على التنين الصغير", "اللي بتلبّسه من الشوب (قبعة + نضارة + حاجة في الرقبة مع بعض) بيظهر على التنين الصغير في الرئيسية وبين الشباتر والملف الشخصي. الصور الكبيرة القديمة اتشالت."),
        Item("info_screen", "ⓘ معلومات المانجا (شكل ٢)", "البانر والصورة في نصه من تحت والاسم تحتها، وبتتغير من قائمة ⋮ بس (مفيش تغيير بالغلط). كل صورة وكل معلومة ليها ⋮ (تسمية، قص، حذف). علّم صور وبعدين: قارن، أو ضمّهم في صورة واحدة، أو اربطهم بخيط أحمر. «لوحة التحقيق»: الصور مدبّسة على لوح وتتحرك وتتربط بخيوط حمرا. كله في النسخة الاحتياطية."),
        Item("investigation", "🔎 وضع التحقيق (جوه ⓘ)", "تبويب رابع في شاشة ⓘ: لوح فيه كل ملاحظاتك وصورك وخرائطك مدبّسة. اسحبها، واربط أي اتنين بخيط (أحمر/أزرق/أخضر/أصفر). اضغط على دبوس يفتحلك محتواه وكل اللي مربوط بيه وتنط من خيط لخيط. «ربط بمانجا تانية» بيوصل دبوس بدبوس في مانجا تانية (بيظهر عند الاتنين وتضغط عليه يفتح الأخرى). «عرض كامل» يعرض كل الملاحظات والصور والروابط مرة واحدة."),
        Item("backup_extras", "خيار «الإضافات» في النسخة الاحتياطية", "في إنشاء نسخة احتياطية: خيار جديد بيشمل كل اللي ضفناه (إعدادات R، البروفايل، الكفرات المتغيرة، شاشات ⓘ والتحقيق، المثبّت، القوائم المخفية). لو شلته من العلامة يتسيب كله بره."),
        Item("chapter_notes_info", "ملاحظات الفصول في ⓘ", "الملاحظات اللي بتكتبها على الفصل من قائمة القارئ ⋮ بتظهر دلوقتي في أول صفحة المعلومات تحت اسم الفصل، ومرتبة بترتيب الفصول. اضغط على ملاحظة تعدّلها أو تمسحها (امسح النص وحفظ)."),
        Item("info_search", "بحث في ⓘ", "مربع بحث فوق صفحة المعلومات يدوّر في المعلومات وملاحظات الفصول (وبرقم الفصل)."),
        Item("info_types", "أنواع المعلومات", "كل معلومة ليها نوع (عام، شخصية، قوة، مكان، حدث) من الزرار الصغير فوقها، وفلتر فوق يعرض نوع واحد."),
        Item("info_pin_fold", "تثبيت وطي المعلومات", "📌 يثبّت المعلومة فوق. النصوص الطويلة بتتطوي ورا «المزيد»."),
        Item("info_chapter_link", "ربط معلومة بفصل", "اكتب رقم الفصل في خانة «عن الفصل» وبعدين «فتح الفصل ▶» يفتح القارئ عليه."),
        Item("info_chnote_pins", "ملاحظات الفصول دبابيس في التحقيق", "ملاحظات الفصول بتظهر على لوح التحقيق كورق أزرق فاتح، تتحرك وتتربط بخيوط زي أي دبوس."),
        Item("info_export", "تصدير ⓘ كملف نصي", "من ⋮ فوق في ⓘ: «تصدير كملف نصي» يعمل ملف فيه كل المعلومات والملاحظات والروابط وتشاركه."),
        Item("smart_park", "التنين يركن في مكان فاضي", "لما يتحرك لوحده بيدوّر على مكان مفيهوش كلام ولا كفرات ويقف فيه. لو الشاشة زحمة كلها بيدخل نص جسمه ورا حرف الشاشة وبيبقى شفاف، وتقدر تسحبه منه. ليه مفتاح في الإعدادات > R."),
        Item("info_link_manga", "🔗 ربط مانجا بمانجا", "أيقونة السلسلة فوق في ⓘ: اكتب اسم مانجا أو مانهوا من نفس العالم، تختارها من القائمة بكفرها، وتتربطوا (من الناحيتين، ومش لازم تكون عندها معلومات). من الأيقونة تفتح اللي مربوط بيها، وفي «التحقيق» تقدر تربط دبابيس المانجتين بخيوط."),
        Item("info_cards", "ⓘ: المعلومات كبطاقات بصور", "صفحة المعلومات بقت بطاقتين جنب بعض: صورة المعلومة (أو أيقونة نوعها) والعنوان وسطرين من النص وشارة الفصل و📌. اضغط على بطاقة تفتح المحرر الكامل: النوع، التثبيت، صور بأي عدد، العنوان، النص بالقوائم والمربعات وروابط الفصول، ورقم الفصل. الصور بتدخل النسخة الاحتياطية."),
        Item("home_acc_fix", "اللبس يظهر على تنين الرئيسية فوراً", "كان بيحتاج تقفل التطبيق. دلوقتي أول ما تلبّس حاجة من الشوب تظهر عليه."),
        Item("badges_side", "شعارات الكومبو على الجنب", "المضاعف والدرع مابقوش فوق التنين: بقوا عمود صغير على الجنب تحت الكلام."),
        Item("profile_gap", "الملف الشخصي من غير فراغ", "الفراغ فوق البانر اتشال وكل حاجة طلعت لفوق."),
        Item("info_white", "أيقونة ⓘ بيضا", "بتتلوّن زي باقي أيقونات الشريط."),
        Item("info_chfilter", "فلتر الفصول ▾ في ⓘ", "تختار فصل وتشوف ملاحظاته ومعلوماته بس."),
        Item("info_pics_board", "صور الملاحظات على اللوحة", "أول صورة للملاحظة بتظهر على الدبوس، وكل صورها في الـ PDF والتفاصيل."),
        Item("info_search_all", "بحث موحّد", "نفس خانة البحث بتجيب كمان الصور والخرائط المطابقة، وبالنوع والرقم."),
        Item("info_timeline", "خط زمني", "زرار 🕒 يرتب المعلومات وملاحظات الفصول بالفصل."),
        Item("info_type_colors", "ألوان الأنواع", "شريط ملوّن على كل كارت حسب النوع."),
        Item("info_zip", "نسخة ⓘ zip واستيراد", "من القائمة: تصدير نسخة كاملة، أو استيرادها على جهاز تاني ودمجها."),
        Item("board_icons", "أيقونات لوحة التحقيق", "كل زرار بقى شعار، وضغطة طويلة عليه تقولك اسمه بيعمل إيه."),
        Item("clock_pill", "ساعة القراءة أنضف", "النسبة أصغر من غير فراغات، والشريط أعلى شوية."),
        Item("tea_glass", "الشاي بيخلص بالتدريج", "الكباية بتفضى في 6 مراحل على 10 ثواني وبعدين فاضية."),
        Item("hang_new", "التنين المعلّق بالشكل الجديد", "في القارئ بس: بيتعلّق بإيده من فوق بتعبيرات مختلفة، لو شديته يتعب ويستسلم. مابقاش يظهر في الرئيسية."),
        Item("combo_keep", "الكومبو ما يضيعش لما تخرج من القارئ", "اضغط اسم المانجا فوق وارجع: الكومبو يفضل شغّال."),
        Item("bag", "الشنطة", "في كارت بين الفصول: امسك التنين ولفّه يمين أو شمال فيعرض ضهره بالشنطة. اضغط على الشنطة تفتح وتطلع فقاعة بحاجاتك."),
        Item("bag_sound", "صوت فتح وقفل الشنطة", "خشخشة وطقة إبزيم عند الفتح، وطقة وخبطة هادية عند القفل."),
        Item("bag_items", "حماية الكومبو ومضاعف XP من الشنطة", "اللي بتشتريه من الشوب بيروح الشنطة وتفعّله إنت بإيدك: الدرع بيظهر جنب التنين، والصاعقة فوقه."),
        Item("combo_card", "كارت نهاية الفصل بنفس الحجم", "+XP وسطر الكومبو بس، وفقاعة عدّاد وقت الكومبو فوق الدرع، و +XP بالأخضر للمضاعف."),
        Item("whatsnew", "قائمة الجديد دي", "زرار «الجديد» بيفتح القائمة دي بدل صفحة جيت هاب، وزرار المشاركة بيطلّع التقرير كملف."),
        Item("tea_walk", "الشاي: يخلص ويروح يجيب غيره", "الكباية بتفضي، يقول جملة ويمشي من جنب، ويرجع بكباية تانية (ويزن عليك لو فضلت واقف)."),
        Item("talk_sound", "صوت كلام التنين", "نغمة صغيرة مع كل حرف في فقاعات التنين (بين الشباتر والمعلّق)."),
        Item("tap_chapter", "اضغط على الفصل المنتهي", "في الكارت، الضغط على الفصل اللي خلص بيفتح قائمة الفصول."),
        Item("hang", "التنين المعلّق من فوق", "بينزل من أعلى الشاشة في القارئ بحجم التنين الصغير، وبيسأل سؤال."),
        Item("reactions", "التنين نفسه بيتفاعل", "غضب وتشجيع بدل الملصقات الكبيرة، و17 ستيكر بالشكل الجديد."),
        Item("sleep_art", "نوم بين الشباتر بالرسم الجديد", "طاقية، تثاؤب، بطانية، نوم تحت البطانية."),
        Item("home_bed", "سرير الشاشة الرئيسية الجديد", "سرير بلحاف كاروهات وطاقية النجوم، وزيزز وفقاعة وهو نايم."),
        Item("no_fall", "التنين ما بيقعش أول ما التطبيق يفتح", "بيظهر ثابت، والسقطة بقت خيار في الإعدادات > R."),
        Item("page_banner", "ضيف الصفحة كبانر", "من قائمة الصفحة في القارئ: «إضافة كبانر» تحط الصفحة في بانرات الملف الشخصي."),
        // old features the owner already tried: is it fixed now?
        Item("o_swipe_chapters", "سحب لفوق في القارئ يفتح الشباتر", "السحب لأعلى من شريط الأدوات يفتح قائمة الفصول القديمة.", old = true),
        Item("o_brightness", "السطوع لآخره", "مفتاح السطوع في شريط الأدوات وأقصى سطوع.", old = true),
        Item("o_chest", "صندوق النهارده (7 أيام)", "الصندوق اليومي وسلسلة الأيام السبعة.", old = true),
        Item("o_shop", "الشوب بالأيقونات والإطارات", "الشوب بعد التعديل: أيقونات ثابتة وكروت.", old = true),
        Item("o_profile_split", "فصل الملف الشخصي عن الإحصائيات", "تبويبات الملف الشخصي والإحصائيات والإنجازات والمستوى والتلبيس والشوب.", old = true),
        Item("o_xp_counter", "عدّاد XP والعملات", "العدّاد في القارئ والملف الشخصي بالأرقام كاملة وعملة كل 1000 XP.", old = true),
        Item("o_lists_speed", "سرعة التحديثات والتحميلات والسجل", "ما بقتش تهنج وانت بتسكرول.", old = true),
    )

    fun mark(m: Int) = when (m) {
        1 -> "✅"
        2 -> "❌"
        else -> "⬜"
    }

    fun report(version: String, marks: Map<String, Int>, notes: Map<String, String> = emptyMap()): String = buildString {
        appendLine("Yokai R - تقرير الجديد - النسخة $version")
        appendLine("✅ اشتغل · ❌ ما اشتغلش · ⬜ ما جرّبتوش")
        appendLine()
        appendLine("== جديد ==")
        items.filter { !it.old }.forEach { appendLine("${mark(marks[it.id] ?: 0)} [${it.id}] ${it.title}" + (notes[it.id]?.takeIf { n -> n.isNotBlank() }?.let { n -> "  -- ملاحظة: $n" } ?: "")) }
        appendLine("== قديم (اتجرّب قبل كده) ==")
        items.filter { it.old }.forEach { appendLine("${mark(marks[it.id] ?: 0)} [${it.id}] ${it.title}" + (notes[it.id]?.takeIf { n -> n.isNotBlank() }?.let { n -> "  -- ملاحظة: $n" } ?: "")) }
        val bad = items.filter { (marks[it.id] ?: 0) == 2 }
        if (bad.isNotEmpty()) {
            appendLine()
            appendLine("اللي ما اشتغلش:")
            bad.forEach { appendLine("- [${it.id}] ${it.title}: ${it.detail}") }
        }
    }
}
