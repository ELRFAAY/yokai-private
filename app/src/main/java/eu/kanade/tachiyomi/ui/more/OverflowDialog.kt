package eu.kanade.tachiyomi.ui.more

import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.biometric.BiometricPrompt
import androidx.core.graphics.ColorUtils
import androidx.core.widget.TextViewCompat
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.lifecycleScope
import androidx.vectordrawable.graphics.drawable.AnimatedVectorDrawableCompat
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.R
import yokai.i18n.MR
import yokai.util.lang.getString
import dev.icerock.moko.resources.compose.stringResource
import eu.kanade.tachiyomi.core.preference.toggle
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.databinding.TachiOverflowLayoutBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.RHiddenLists
import eu.kanade.tachiyomi.util.lang.addBetaTag
import eu.kanade.tachiyomi.util.lang.withSubtitle
import eu.kanade.tachiyomi.util.system.AuthenticatorUtil
import eu.kanade.tachiyomi.util.system.AuthenticatorUtil.isAuthenticationSupported
import eu.kanade.tachiyomi.util.system.AuthenticatorUtil.startAuthentication
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.openInBrowser
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import uy.kohesive.injekt.injectLazy
import yokai.domain.category.interactor.GetCategories
import android.R as AR

class OverflowDialog(activity: MainActivity) : Dialog(activity, R.style.OverflowDialogTheme) {

    val binding = TachiOverflowLayoutBinding.inflate(activity.layoutInflater, null, false)
    val preferences: PreferencesHelper by injectLazy()
    private val getCategories: GetCategories by injectLazy()

    init {
        setContentView(binding.root)

        binding.overflowCardView.backgroundTintList = ColorStateList.valueOf(
            ColorUtils.blendARGB(
                activity.getResourceColor(R.attr.background),
                activity.getResourceColor(R.attr.colorSecondary),
                0.075f,
            ),
        )
        binding.touchOutside.setOnClickListener {
            cancel()
        }
        val incogText = context.getString(MR.strings.incognito_mode)
        with(binding.incognitoModeItem) {
            val titleText = context.getString(
                if (preferences.incognitoMode().get()) {
                    MR.strings.turn_off_
                } else {
                    MR.strings.turn_on_
                },
                incogText,
            )
            val subtitleText = context.getString(MR.strings.pauses_reading_history)
            text = titleText.withSubtitle(context, subtitleText)
            setIcon(
                if (preferences.incognitoMode().get()) {
                    R.drawable.ic_incognito_24dp
                } else {
                    R.drawable.ic_glasses_24dp
                },
            )
            setOnClickListener {
                preferences.incognitoMode().toggle()
                val incog = preferences.incognitoMode().get()
                val newTitle = context.getString(
                    if (incog) {
                        MR.strings.turn_off_
                    } else {
                        MR.strings.turn_on_
                    },
                    incogText,
                )
                text = newTitle.withSubtitle(context, subtitleText)
                val drawable = AnimatedVectorDrawableCompat.create(
                    context,
                    if (incog) {
                        R.drawable.anim_read_to_incog
                    } else {
                        R.drawable.anim_incog_to_read
                    },
                )
                setIcon(drawable)
                (getIcon() as? AnimatedVectorDrawableCompat)?.start()
            }
        }
        binding.settingsItem.setOnClickListener {
            activity.showSettings()
            dismiss()
        }

        binding.helpItem.setOnClickListener {
            activity.openInBrowser(URL_HELP)
            dismiss()
        }

        val vName = "v${BuildConfig.VERSION_NAME}".substringBefore("-")
        val newVName = buildSpannedString {
            color(context.getResourceColor(AR.attr.textColorSecondary)) {
                append(vName)
            }
            if (BuildConfig.BETA) {
                append("".addBetaTag(context, false))
            }
        }

        binding.aboutItem.text = context.getString(MR.strings.about).withSubtitle(newVName)

        binding.aboutItem.setOnClickListener {
            activity.showAbout()
            dismiss()
        }

        // R: "الإحصائيات" is now called "الملف الشخصي", and the dragon's level screen sits right under it
        binding.statsItem.text = "الملف الشخصي"
        binding.statsItem.setOnClickListener {
            activity.showStats()
            dismiss()
        }
        // R: the dragon-level entry shows the owner's dragon-head icon in its own colours (never tinted flat)
        binding.dragonLevelItem.keepIconColors = true
        binding.dragonLevelItem.setIcon(R.drawable.ic_r_dragon)
        binding.dragonLevelItem.setIconColor(0)
        binding.dragonLevelItem.setOnClickListener {
            activity.showDragonLevel()
            dismiss()
        }

        // R: compact rank card on top of the menu (switch in Settings > R). It opens ONE merged screen (profile /
        // statistics / dragon level / outfits), so the two separate rows are hidden while the card is on.
        if (preferences.rRankCard().get()) {
            binding.rankCardHolder.isVisible = true
            binding.statsItem.isVisible = false
            binding.dragonLevelItem.isVisible = false
            binding.rankCardHolder.addView(RRankCardView(context).apply {
                setOnClickListener {
                    eu.kanade.tachiyomi.ui.more.stats.RHubTabs.pendingTab = eu.kanade.tachiyomi.ui.more.stats.RHubTabs.PROFILE
                    activity.showStats()
                    dismiss()
                }
            })
        }

        // R: the hidden-files vault moved to the library's filter sheet (RVault); this old row stays hidden
        binding.hideListsItem.isVisible = false
        // R (owner 1 Dec): the 3-dots menu has the "what's new / tests" list (tick ✅ / ❌, notes, share as a file)
        binding.hideListsItem.text = "الجديد والتجارب"
        binding.hideListsItem.setIcon(R.drawable.ic_new_releases_outline_24dp)
        binding.hideListsItem.isVisible = true
        binding.hideListsItem.setOnClickListener {
            eu.kanade.tachiyomi.ui.main.RWhatsNewActivity.open(context)
            dismiss()
        }

        binding.overflowCardView.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = activity.toolbarHeight - 2.dpToPx
        }
        window?.let { window ->
            window.navigationBarColor = Color.TRANSPARENT
            window.decorView.fitsSystemWindows = true
            val wic = WindowInsetsControllerCompat(window, window.decorView)
            wic.isAppearanceLightStatusBars = false
            wic.isAppearanceLightNavigationBars = false
        }
    }

    private companion object {
        private const val URL_HELP = "https://tachiyomi.org/docs/guides/troubleshooting/"
    }
}
