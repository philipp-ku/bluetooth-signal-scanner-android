package de.btsignal.meter.ui

import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import de.btsignal.meter.R
import de.btsignal.meter.ui.theme.Palette
import de.btsignal.meter.ui.theme.dpInt

/** The "Open-source licenses" dialog; Apache License 2.0 requires shipping these notices with the APK. */
object LicensesDialog {

    /** Shows the dialog. */
    fun show(context: Context): AlertDialog = AlertDialog.Builder(context)
        .setTitle(R.string.licenses_link)
        .setView(createContent(context))
        .setPositiveButton(R.string.licenses_close, null)
        .show()

    /**
     * Builds the scrollable content: own license, bundled libraries, Bluetooth SIG data and the
     * full Apache License text.
     *
     * @param context used to create the views and to read the texts.
     * @return the content view.
     */
    fun createContent(context: Context): ScrollView {
        val padding = context.dpInt(16f)
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding / 2, padding, padding / 2)
        }
        fun section(heading: String, body: String, monospace: Boolean = false) {
            column.addView(
                TextView(context).apply {
                    text = heading
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(0, padding / 2, 0, context.dpInt(4f))
                },
            )
            column.addView(
                TextView(context).apply {
                    text = body
                    textSize = if (monospace) 10f else 13f
                    if (monospace) typeface = Typeface.MONOSPACE
                    setTextIsSelectable(true)
                },
            )
        }
        section(context.getString(R.string.licenses_app_heading), context.getString(R.string.licenses_app_body))
        section(
            context.getString(R.string.licenses_libraries_heading),
            context.getString(R.string.licenses_libraries_intro) + "\n\n" + librariesText(context),
        )
        section(context.getString(R.string.licenses_data_heading), context.getString(R.string.licenses_data_body))
        section(context.getString(R.string.licenses_apache_heading), apacheLicenseText(context), monospace = true)
        return ScrollView(context).apply {
            setBackgroundColor(Palette.BACKGROUND)
            tag = "licenses"
            addView(column)
            column.forEachText { it.setTextColor(Palette.TEXT) }
        }
    }

    /** Lists the libraries from the `artifacts.json` that Licensee generates from the runtime classpath. */
    private fun librariesText(context: Context): String = LicenseNotices.readAsset(context).joinToString("\n") {
        context.getString(R.string.licenses_library_entry, it.name, it.version, it.licenses)
    }

    private fun apacheLicenseText(context: Context): String =
        context.resources.openRawResource(R.raw.license_apache_2_0).bufferedReader().use { it.readText() }

    private fun LinearLayout.forEachText(action: (TextView) -> Unit) {
        for (i in 0 until childCount) (getChildAt(i) as? TextView)?.let(action)
    }
}
