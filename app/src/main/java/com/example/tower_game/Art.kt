package com.example.tower_game

import android.content.res.Resources
import android.graphics.*
import kotlin.math.min

const val INK = 0xff091620.toInt()
const val NAVY = 0xff152a38.toInt()
const val SLATE = 0xff3d5761.toInt()
const val CREAM = 0xfffff3d9.toInt()
const val GOLD = 0xffffd780.toInt()
const val BRONZE = 0xffad814a.toInt()
const val MUTED = 0xffc3d0ce.toInt()
const val MINT = 0xff96f5c2.toInt()

class Art(res: Resources) {
    lateinit var c: Canvas
    private val previews = arrayOf(
        R.drawable.realm0, R.drawable.realm1, R.drawable.realm2, R.drawable.realm3,
        R.drawable.realm4, R.drawable.realm5, R.drawable.realm6, R.drawable.realm7,
        R.drawable.realm8, R.drawable.realm9, R.drawable.realm10, R.drawable.realm11
    ).map { id -> lazy { BitmapFactory.decodeResource(res,id) } }
    fun landscape(field: Field, target: RectF) {
        paint.alpha = 255
        c.drawBitmap(previews[field.ordinal].value,null,target,paint)
    }
    private val cover by lazy { BitmapFactory.decodeResource(res,R.drawable.citadel) }
    // Canvas may ignore mipmaps for a source rectangle in an atlas. Decode a
    // smaller sheet for the HUD so tiny lines do not shimmer or turn to noise.
    private val iconOptions = BitmapFactory.Options().apply {
        inSampleSize = if (res.displayMetrics.widthPixels < 900) 4 else 2
    }
    private val towers by lazy { BitmapFactory.decodeResource(res,R.drawable.bastions) }
    private val towerIcons by lazy { BitmapFactory.decodeResource(res,R.drawable.bastions,iconOptions) }
    private val props by lazy { BitmapFactory.decodeResource(res,R.drawable.woodland, BitmapFactory.Options().apply { inSampleSize=2 }) }
    private val paper by lazy { BitmapFactory.decodeResource(res,R.drawable.codex_page) }
    private val towerTiles by lazy { cells(towers) }
    private val smallTiles by lazy { cells(towerIcons) }
    private val sceneryTiles by lazy { cells(props) }
    private fun cells(sheet:Bitmap) = Array(12) { i ->
        val x=i%4
        val y=i/4
        val dx = maxOf(1,sheet.width/300)
        val dy = maxOf(1,sheet.height/170)
        Rect(x*sheet.width/4+dx,y*sheet.height/3+dy,(x+1)*sheet.width/4-dx,(y+1)*sheet.height/3-dy)
    }

    fun panorama(height: Float) {
        val scale = maxOf(400f / cover.width,height / cover.height)
        val width = cover.width*scale
        paint.alpha = 255
        rect.set(200f-width/2,0f,200f+width/2,cover.height*scale)
        c.drawBitmap(cover,null,rect,paint)
    }
    fun galleryPaper(height: Float) {
        rect.set(0f,0f,400f,height)
        paint.alpha = 255
        c.drawBitmap(paper,null,rect,paint)
    }

    private val enemies by lazy { BitmapFactory.decodeResource(res, R.drawable.bestiary) }
    private val enemyIcons by lazy { BitmapFactory.decodeResource(res, R.drawable.bestiary,iconOptions) }
    // Separate the opaque ink from the thin wash of the page, even over a dark HUD.
    private val inkFilter = ColorMatrixColorFilter(floatArrayOf(
        1f,0f,0f,0f,0f, 0f,1f,0f,0f,0f, 0f,0f,1f,0f,0f, 0f,0f,0f,8f,-1696f))
    private val portraits by lazy { faces(enemies) }
    private val smallFaces by lazy { faces(enemyIcons) }
    private fun faces(sheet: Bitmap) = Array(Mob.entries.size) { i ->
        val x=i%4
        val y=i/4
        Rect(x*sheet.width/4+1, y*sheet.height/2+1,(x+1)*sheet.width/4-1,(y+1)*sheet.height/2-1)
    }

    fun mobPortrait(mob: Mob, x: Float, y: Float, size: Float) {
        val r = size / 2
        rect.set(x-r, y-r, x+r, y+r)
        paint.alpha = 255
        paint.colorFilter = inkFilter
        if (size <= 112f) c.drawBitmap(enemyIcons,smallFaces[mob.ordinal],rect,paint)
        else c.drawBitmap(enemies, portraits[mob.ordinal], rect, paint)
        paint.colorFilter = null
    }

    private val heart=Path().apply {
        moveTo(0f,11f)
        cubicTo(-24f,-5f,-7f,-18f,0f,-8f)
        cubicTo(7f,-18f,24f,-5f,0f,11f)
        close()
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        textLocales = res.configuration.locales
    }
    fun updateTextLocales(res: Resources) { paint.textLocales = res.configuration.locales }
    private val titleFont = Typeface.create("serif", Typeface.BOLD)
    private val bold = Typeface.create("sans-serif-medium", Typeface.BOLD)
    private val regular = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val rect = RectF()

    fun sprite(id: Int, x: Float, y: Float, w: Float, h: Float = w, alpha: Int = 255) {
        val side=min(w,h)
        if(id==10 || id==11) {
            c.save()
            c.translate(x,y)
            c.scale(side/29f,side/29f)
            if(id==10) {
                oval(0f,1f,12f,12f,0xffac591c.toInt())
                oval(0f,-1f,12f,12f,0xffffdf65.toInt())
                oval(0f,-1f,9f,9f,0xffe78616.toInt())
                diamond(0f,-1f,9f,0xffffda36.toInt())
                line(-6f,-6f,-3f,-8f,CREAM,2f)
            } else {
                paint.color=0xff981f44.toInt()
                c.translate(0f,2f)
                c.drawPath(heart,paint)
                c.translate(0f,-2f)
                paint.color=0xffff445a.toInt()
                c.drawPath(heart,paint)
                oval(-6f,-6f,3.3f,2.4f,0xffffadb8.toInt())
            }
            c.restore()
            return
        }
        rect.set(x-side/2,y-side/2,x+side/2,y+side/2)
        paint.alpha=alpha
        if (id==9) {
            c.drawBitmap(props,sceneryTiles[Scenery.KEEP.ordinal],rect,paint)
        } else if (side <= 80f) {
            c.drawBitmap(towerIcons,smallTiles[Tower.entries[id-20].plate],rect,paint)
        } else {
            c.drawBitmap(towers,towerTiles[Tower.entries[id-20].plate],rect,paint)
        }
        paint.alpha=255
    }

    private val halos=mutableMapOf<Int,RadialGradient>()
    fun halo(x:Float,y:Float,r:Float,color:Int,strength:Float=1f) {
        if(r<=0 || strength<=0) return
        paint.shader=halos.getOrPut(color) {
            RadialGradient(0f,0f,1f,color or 0xff000000.toInt(),color and 0xffffff,Shader.TileMode.CLAMP)
        }
        paint.alpha=(strength*255).toInt().coerceIn(0,255)
        c.save()
        c.translate(x,y)
        c.scale(r,r)
        c.drawCircle(0f,0f,1f,paint)
        c.restore()
        paint.shader=null
        paint.alpha=255
    }

    fun box(x: Float, y: Float, w: Float, h: Float, r: Float, fill: Int,
            bottom: Int = fill, edge: Int = 0, stroke: Float = 1f) {
        paint.color = fill
        if (bottom != fill) paint.shader = LinearGradient(x,y,x,y+h,fill,bottom,Shader.TileMode.CLAMP)
        c.drawRoundRect(x,y,x+w,y+h,r,r,paint)
        paint.shader = null
        if (edge != 0) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke
            paint.color = edge
            c.drawRoundRect(x,y,x+w,y+h,r,r,paint)
            paint.style = Paint.Style.FILL
        }
    }

    fun oval(x: Float, y: Float, rx: Float, ry: Float, color: Int, stroke: Float = 0f) {
        paint.color = color
        paint.strokeWidth = stroke
        if (stroke > 0) paint.style = Paint.Style.STROKE
        c.drawOval(x-rx,y-ry,x+rx,y+ry,paint)
        paint.style = Paint.Style.FILL
    }

    fun line(x: Float, y: Float, x2: Float, y2: Float, color: Int, width: Float = 1f) {
        paint.color = color
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = width
        c.drawLine(x,y,x2,y2,paint)
    }

    fun diamond(x: Float, y: Float, size: Float, color: Int) {
        c.save()
        c.rotate(45f,x,y)
        box(x-size/2,y-size/2,size,size,.5f,color)
        c.restore()
    }

    fun text(s: String, x: Float, centerY: Float, size: Float, color: Int = CREAM,
             title: Boolean = false, light: Boolean = false, maxW: Float = 400f) {
        paint.color = color
        paint.typeface = if (title) titleFont else if (light) regular else bold
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = size
        val width = paint.measureText(s)
        if (width > maxW) paint.textSize *= maxW / width
        c.drawText(s, x, centerY - (paint.ascent() + paint.descent()) / 2, paint)
    }

    fun button(x: Float, y: Float, w: Float, h: Float, label: String, primary: Boolean = false,
               size: Float = 16f, enabled: Boolean = true) {
        val gold = primary && enabled
        val border=if(gold) 0xffffe8a9.toInt() else if(enabled) 0xffb18c5a.toInt() else SLATE
        val r=if(w>70) 6f else 9f
        box(x,y+3,w,h,r,if (gold) 0xff643318.toInt() else 0xff06101c.toInt())
        box(x,y,w,h,r,if (gold) 0xffffd681.toInt() else 0xff274352.toInt(),
            if (gold) 0xffd68c37.toInt() else 0xff0a1a28.toInt(),border,1.3f)
        if (w>100) {
            box(x+3,y+3,w-6,h-6,r*.63f,0,edge=if (gold) 0x996c371f.toInt() else 0x4498a7a5)
            if (w>120 && enabled) for(cx in listOf(x+8,x+w-8)) {
                diamond(cx,y+h/2,5f,if(gold) 0xff924717.toInt() else BRONZE)
                diamond(cx,y+h/2,2f,CREAM)
            }
        }
        text(label,x+w/2,y+h/2,size,if (gold) 0xff422416.toInt() else if (enabled) CREAM else MUTED,
            maxW = if(enabled && w>120) w-24 else w-10)
    }
}
