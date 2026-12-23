package com.policyboss.policybosspro.feature.pospDocs.ui.crop

import android.annotation.SuppressLint
import android.content.Context
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import com.canhub.cropper.CropImageView

/**
 * Lets [CropImageView] sit in a Compose screen. The library's view asks for a new layout every time it
 * is laid out; passed on to Compose, that never ends and the screen freezes. This stops it here.
 */
@SuppressLint("ViewConstructor") // Never used from XML
class PospCropViewContainer(context: Context, private val cropView: CropImageView) : FrameLayout(context) {

    private var isInLayout = false

    init {
        addView(cropView, LayoutParams(MATCH_PARENT, MATCH_PARENT))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // The view also replaces its own size with a fixed one; always fill the space instead
        cropView.layoutParams.width = MATCH_PARENT
        cropView.layoutParams.height = MATCH_PARENT
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        isInLayout = true
        super.onLayout(changed, left, top, right, bottom)
        isInLayout = false
    }

    override fun requestLayout() {
        if (!isInLayout) super.requestLayout()
    }
}
