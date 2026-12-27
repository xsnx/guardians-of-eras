package com.example.tower_game

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.*

internal const val TAU = 6.2831853f
internal data class V(val x:Float,val y:Float,val z:Float) {
    operator fun plus(b:V) = V(x+b.x,y+b.y,z+b.z)
    operator fun minus(b:V) = V(x-b.x,y-b.y,z-b.z)
    operator fun times(t:Float) = V(x*t,y*t,z*t)
    fun cross(b:V) = V(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x)
    fun unit() = this * (1f/sqrt(x*x+y*y+z*z).coerceAtLeast(.0001f))
}
internal fun v(x:Number,y:Number,z:Number) = V(x.toFloat(),y.toFloat(),z.toFloat())
internal fun tint(c:Int, n:Float):Int {
    fun channel(k:Int) = (((c shr k) and 255)*n).toInt().coerceIn(0,255) shl k
    return (c and -0x1000000) or channel(16) or channel(8) or channel(0)
}

// Right-handed world. Y points up. Parts share an animation channel so that
// one vertex buffer can represent an articulated model in both render passes.
internal class Sculpt {
    private var data = FloatArray(16384)
    private var used = 0
    var joint = 0
    private var origin = V(0f,0f,0f)
    private var scale = 1f
    private var cosA = 1f
    private var sinA = 0f

    fun group(x:Number,y:Number,z:Number,s:Float=1f,yaw:Float=0f,draw:Sculpt.()->Unit) {
        val old = origin
        val a = cosA
        val b = sinA
        val size = scale
        val part = joint
        origin = project(v(x,y,z))
        scale *= s
        cosA = a*cos(yaw)-b*sin(yaw)
        sinA = b*cos(yaw)+a*sin(yaw)
        draw()
        origin = old
        cosA = a
        sinA = b
        scale = size
        joint = part
    }
    internal fun project(p:V) = V(origin.x + (cosA*p.x+sinA*p.z)*scale,
        origin.y+p.y*scale,origin.z+(cosA*p.z-sinA*p.x)*scale)
    internal fun vertex(p:V,n:V,c:Int) {
        if (used+11>data.size) data=data.copyOf(data.size*2)
        data[used++]=p.x
        data[used++]=p.y
        data[used++]=p.z
        data[used++]=n.x
        data[used++]=n.y
        data[used++]=n.z
        data[used++]=((c shr 16) and 255)/255f
        data[used++]=((c shr 8) and 255)/255f
        data[used++]=(c and 255)/255f
        data[used++]=(c ushr 24)/255f
        data[used++]=joint.toFloat()
    }
    fun tri(a:V,b:V,c:V,color:Int) {
        val p=project(a)
        val q=project(b)
        val r=project(c)
        val normal=(q-p).cross(r-p).unit()
        vertex(p,normal,color)
        vertex(q,normal,color)
        vertex(r,normal,color)
    }
    fun quad(a:V,b:V,c:V,d:V,color:Int) {
        tri(a,b,c,color)
        tri(a,c,d,color)
    }

    // Frustum with individually lit facets, including both end caps.
    private fun lathe(a:V,b:V,u:V,w:V,r:Float,t:Float,color:Int,n:Int,caps:Boolean=true) {
        var p=a+u*r
        var q=b+u*t
        for (i in 1..n) {
            val angle=TAU*i/n
            val rim=u*cos(angle)+w*sin(angle)
            val h=a+rim*r
            val k=b+rim*t
            if (r>0) {
                tri(p,q,h,color)
                if (caps) tri(a,p,h,color)
            }
            if (t>0) {
                tri(h,q,k,color)
                if (caps) tri(b,k,q,color)
            }
            p=h
            q=k
        }
    }
    fun tube(x:Number,y:Number,z:Number,r:Number,top:Number,height:Number,color:Int,n:Int=12,depth:Float=1f) {
        val p=v(x,y,z)
        lathe(p,p+v(0,height,0),v(1,0,0),v(0,0,depth),r.toFloat(),top.toFloat(),color,n)
    }
    fun rod(a:V,b:V,r:Number,color:Int,top:Number=r,n:Int=7) {
        val axis=(b-a).unit()
        val u=axis.cross(if (abs(axis.y)<.96f) v(0,1,0) else v(0,0,1)).unit()
        lathe(a,b,u,u.cross(axis),r.toFloat(),top.toFloat(),color,n)
    }
    // Y is the bottom of a block. Ellipsoids use their center.
    fun block(x:Number,y:Number,z:Number,width:Number,height:Number,depth:Number,color:Int) {
        val p=v(x,y,z)
        val dx=v(width.toFloat()*.5f,0,0)
        val dz=v(0,0,depth.toFloat()*.5f)
        val dy=v(0,height,0)
        val a=p-dx-dz
        val b=p+dx-dz
        val c=p+dx+dz
        val d=p-dx+dz
        quad(a,b,c,d,color)
        quad(d+dy,c+dy,b+dy,a+dy,color)
        quad(a,a+dy,b+dy,b,color)
        quad(b,b+dy,c+dy,c,color)
        quad(c,c+dy,d+dy,d,color)
        quad(d,d+dy,a+dy,a,color)
    }
    fun oval(x:Number,y:Number,z:Number,rx:Number,ry:Number,rz:Number,color:Int,n:Int=8,layers:Int=5) {
        val p=v(x,y,z)
        val u=v(rx,0,0)
        val w=v(0,0,rz)
        var a=p-v(0,ry,0)
        var r=0f
        for (i in 1..layers) {
            val theta=(i.toFloat()/layers-.5f)*TAU*.5f
            val b=p+v(0,ry.toFloat()*sin(theta),0)
            val t=max(0f,cos(theta))
            lathe(a,b,u,w,r,t,color,n,false)
            r=t
            a=b
        }
    }
    fun buffer():FloatBuffer {
        val out=ByteBuffer.allocateDirect(used*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        out.put(data,0,used)
        out.position(0)
        return out
    }
}

internal const val BRASS = 0xf6a736
internal const val SUN = 0xffdc74
internal const val OAK = 0xa15129
internal const val BARK = 0x512939
internal const val DARK = 0x24203d
internal const val STONE = 0xafa8ad
internal const val IVORY = 0xffe6ba
internal const val STEEL = 0x627497
internal const val BLUE = 0x2050bf
internal const val TURQUOISE = 0x18cfdd
internal const val RUBY = 0xd82747
internal const val LIT = -0x1000000
internal const val GLOW = 0x62000000
