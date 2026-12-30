package com.example.ui

import android.app.AlertDialog
import android.content.Context
import android.content.DialogInterface
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.R

/**
 * Native Apple iOS/macOS 27.3.1 Liquid Glass modal builder.
 * Drop-in aesthetic replacement for stock Android AlertDialog.Builder that keeps full
 * D-Pad focusability, 48dp minimum touch targets, frosted sapphire glass surfaces,
 * hairline dividers, and Apple pill buttons across phone, tablet, and TV.
 */
object AppleDialog {

    class Builder(private val context: Context) {
        private var title: CharSequence? = null
        private var message: CharSequence? = null
        private var customView: View? = null
        private var items: Array<out CharSequence>? = null
        private var itemsListener: DialogInterface.OnClickListener? = null
        private var singleChoiceItems: Array<out CharSequence>? = null
        private var checkedItem: Int = -1
        private var singleChoiceListener: DialogInterface.OnClickListener? = null
        private var positiveText: CharSequence? = null
        private var positiveListener: DialogInterface.OnClickListener? = null
        private var negativeText: CharSequence? = null
        private var negativeListener: DialogInterface.OnClickListener? = null
        private var neutralText: CharSequence? = null
        private var neutralListener: DialogInterface.OnClickListener? = null
        private var cancelable: Boolean = true

        fun setTitle(text: CharSequence?): Builder {
            title = text
            return this
        }

        fun setMessage(text: CharSequence?): Builder {
            message = text
            return this
        }

        fun setView(view: View): Builder {
            customView = view
            return this
        }

        fun setItems(items: Array<out CharSequence>, listener: DialogInterface.OnClickListener?): Builder {
            this.items = items
            this.itemsListener = listener
            return this
        }

        fun setSingleChoiceItems(
            items: Array<out CharSequence>,
            checkedItem: Int,
            listener: DialogInterface.OnClickListener?
        ): Builder {
            this.singleChoiceItems = items
            this.checkedItem = checkedItem
            this.singleChoiceListener = listener
            return this
        }

        fun setPositiveButton(text: CharSequence?, listener: DialogInterface.OnClickListener?): Builder {
            positiveText = text
            positiveListener = listener
            return this
        }

        fun setNegativeButton(text: CharSequence?, listener: DialogInterface.OnClickListener?): Builder {
            negativeText = text
            negativeListener = listener
            return this
        }

        fun setNeutralButton(text: CharSequence?, listener: DialogInterface.OnClickListener?): Builder {
            neutralText = text
            neutralListener = listener
            return this
        }

        fun setCancelable(flag: Boolean): Builder {
            cancelable = flag
            return this
        }

        fun create(): AlertDialog {
            val dm = context.resources.displayMetrics
            val dp = { value: Int -> (value * dm.density).toInt() }
            val typeface = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()

            val dialog = AlertDialog.Builder(context, R.style.Theme_TiviAutoPro_LiquidDialog)
                .setCancelable(cancelable)
                .create()

            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = ContextCompat.getDrawable(context, R.drawable.bg_liquid_glass_dialog)
                setPadding(dp(20), dp(18), dp(20), dp(16))
            }

            if (!title.isNullOrBlank()) {
                val titleView = TextView(context).apply {
                    text = title
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                    setTypeface(typeface, Typeface.BOLD)
                    letterSpacing = -0.02f
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(dp(2), 0, dp(2), dp(if (message.isNullOrBlank()) 8 else 6))
                }
                root.addView(
                    titleView,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }

            if (!message.isNullOrBlank()) {
                val msgScroll = ScrollView(context)
                val msgView = TextView(context).apply {
                    text = message
                    setTextColor(ContextCompat.getColor(context, R.color.tivi_text_secondary))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                    this.typeface = typeface
                    setLineSpacing(dp(3).toFloat(), 1.0f)
                    setPadding(dp(2), 0, dp(2), dp(10))
                }
                msgScroll.addView(msgView)
                root.addView(
                    msgScroll,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        weight = 0f
                    }
                )
            }

            customView?.let { view ->
                (view.parent as? ViewGroup)?.removeView(view)
                root.addView(
                    view,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(8)
                    }
                )
            }

            val listItems = singleChoiceItems ?: items
            if (listItems != null && listItems.isNotEmpty()) {
                val isSingleChoice = singleChoiceItems != null
                val listView = ListView(context).apply {
                    divider = ContextCompat.getDrawable(context, R.drawable.bg_liquid_glass_divider)
                    dividerHeight = 1
                    isVerticalScrollBarEnabled = true
                    selector = ColorDrawable(Color.TRANSPARENT)
                    overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
                    setPadding(0, dp(2), 0, dp(2))
                    clipToPadding = false
                }
                val adapter = object : ArrayAdapter<CharSequence>(context, 0, listItems.toList()) {
                    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                        val row = (convertView as? LinearLayout) ?: LinearLayout(context).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            minimumHeight = dp(48)
                            background = ContextCompat.getDrawable(context, R.drawable.bg_focus_item)
                            setPadding(dp(12), dp(10), dp(12), dp(10))
                            val label = TextView(context).apply {
                                id = android.R.id.text1
                                isDuplicateParentStateEnabled = true
                                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                                this.typeface = typeface
                                setLineSpacing(dp(2).toFloat(), 1.0f)
                                setTextColor(ContextCompat.getColorStateList(context, R.color.selector_tv_item_text_primary))
                            }
                            addView(
                                label,
                                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                            )
                            val check = ImageView(context).apply {
                                id = android.R.id.icon
                                setImageResource(R.drawable.ic_apple_check)
                                contentDescription = null
                                visibility = View.GONE
                            }
                            addView(
                                check,
                                LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                                    marginStart = dp(10)
                                }
                            )
                        }
                        val label = row.findViewById<TextView>(android.R.id.text1)
                        val check = row.findViewById<ImageView>(android.R.id.icon)
                        label.text = getItem(position)
                        val selected = isSingleChoice && position == checkedItem
                        row.isSelected = selected
                        check.visibility = if (selected) View.VISIBLE else View.GONE
                        return row
                    }
                }
                listView.adapter = adapter
                listView.setOnItemClickListener { _, _, position, _ ->
                    if (isSingleChoice) {
                        checkedItem = position
                        singleChoiceListener?.onClick(dialog, position)
                        adapter.notifyDataSetChanged()
                    } else {
                        dialog.dismiss()
                        itemsListener?.onClick(dialog, position)
                    }
                }
                val maxListHeight = (dm.heightPixels * 0.52f).toInt().coerceAtLeast(dp(192))
                val hasMultiLine = listItems.any { it.contains('\n') }
                val rowEstPx = dp(if (hasMultiLine) 66 else 52)
                val estHeight = (listItems.size * rowEstPx).coerceAtMost(maxListHeight)
                root.addView(
                    listView,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        estHeight
                    ).apply {
                        topMargin = dp(2)
                        bottomMargin = dp(10)
                    }
                )
            }

            if (positiveText != null || negativeText != null || neutralText != null) {
                val bar = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(6), 0, 0)
                }

                fun makeButton(
                    label: CharSequence,
                    isPrimary: Boolean,
                    listener: DialogInterface.OnClickListener?
                ): Button {
                    val isDestructive = isPrimary && isDestructiveLabel(label.toString())
                    val bgRes = when {
                        isDestructive -> R.drawable.bg_liquid_glass_danger
                        isPrimary -> R.drawable.bg_focus_button_primary
                        else -> R.drawable.bg_focus_button
                    }
                    return Button(context).apply {
                        text = label
                        isAllCaps = false
                        minimumHeight = dp(48)
                        minWidth = dp(74)
                        setPadding(dp(16), 0, dp(16), 0)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                        setTypeface(typeface, Typeface.BOLD)
                        background = ContextCompat.getDrawable(context, bgRes)
                        isFocusable = true
                        when {
                            isDestructive -> setTextColor(ContextCompat.getColorStateList(context, R.color.selector_apple_danger_text))
                            isPrimary -> setTextColor(Color.WHITE)
                            else -> setTextColor(ContextCompat.getColorStateList(context, R.color.selector_apple_button_text))
                        }
                        setOnClickListener {
                            dialog.dismiss()
                            val which = if (isPrimary) DialogInterface.BUTTON_POSITIVE else DialogInterface.BUTTON_NEGATIVE
                            listener?.onClick(dialog, which)
                        }
                    }
                }

                neutralText?.let { label ->
                    val btn = makeButton(label, isPrimary = false, listener = neutralListener)
                    bar.addView(btn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)))
                }

                bar.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))

                negativeText?.let { label ->
                    val btn = makeButton(label, isPrimary = false, listener = negativeListener)
                    bar.addView(
                        btn,
                        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)).apply {
                            marginStart = dp(8)
                        }
                    )
                }

                positiveText?.let { label ->
                    val btn = makeButton(label, isPrimary = true, listener = positiveListener)
                    bar.addView(
                        btn,
                        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)).apply {
                            marginStart = dp(8)
                        }
                    )
                }

                root.addView(
                    bar,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }

            dialog.setView(root, 0, 0, 0, 0)
            dialog.setOnShowListener {
                dialog.window?.let { win ->
                    win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                    val targetWidth = (dm.widthPixels * 0.86f).toInt().coerceAtMost(dp(440))
                    win.setLayout(targetWidth, WindowManager.LayoutParams.WRAP_CONTENT)
                    win.setDimAmount(0.56f)
                    win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    win.decorView.setPadding(0, 0, 0, 0)
                }
            }
            return dialog
        }

        fun show(): AlertDialog = create().also { it.show() }

        private fun isDestructiveLabel(label: String): Boolean {
            return label.contains("删除") ||
                label.contains("清空") ||
                label.contains("重置") ||
                label.contains("清除")
        }
    }
}
