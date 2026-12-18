package com.netvpn.app

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory

object Ui {
    fun circleLogo(ctx: Context): Drawable {
        val bmp = BitmapFactory.decodeResource(ctx.resources, R.drawable.logo)
        val d = RoundedBitmapDrawableFactory.create(ctx.resources, bmp)
        d.isCircular = true
        return d
    }
}
