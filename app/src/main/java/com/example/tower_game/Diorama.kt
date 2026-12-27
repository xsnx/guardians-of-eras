package com.example.tower_game

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLUtils
import android.opengl.GLES30.*
import android.opengl.GLSurfaceView
import java.nio.ByteBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

// Only immutable frame descriptions cross the UI / GL thread boundary.
internal data class Actor(val id:Int, val x:Float,val z:Float,val height:Float=0f,
    val size:Float=1f,val angle:Float=0f,val step:Float=0f,val recoil:Float=0f,
    val ice:Float=0f,val hit:Float=0f)
internal data class Scene(val map:Field?,val time:Float,val left:Int,val top:Int,
    val w:Int,val h:Int,val worldW:Float,val worldH:Float,val scrollX:Float,val scrollY:Float,
    val actors:List<Actor>,val gallery:Boolean=false,val painted:Boolean=false)

internal const val PAD=1
internal const val ARROW=2
internal const val STONE_BALL=3
internal const val PAINTED_PAD=4
internal const val PAINTED_BASE=144
internal const val INVADER=10
internal const val BASE=20
internal const val HEAD=100
internal const val CREST=120
internal fun bodyId(t:Tower,level:Int)=BASE+t.ordinal*MAX_LEVEL+level-1
internal fun crestId(path:Branch,rank:Int)=CREST+path.ordinal*MAX_UPGRADES+rank-1
private const val TERRAIN=200
private const val FLOOR=201
private const val ISLAND=202
private const val DISPLAY=203
private const val SHADOW_SIZE=1536

class KingdomView(context:Context): GLSurfaceView(context) {
    private val artist = Diorama(context)
    internal val displayedMap get() = artist.displayedMap
    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser { egl, display ->
            // Some mobile drivers only supply non-multisampled window surfaces.
            fun choose(samples:Int): EGLConfig? {
                val attributes=intArrayOf(EGL10.EGL_RENDERABLE_TYPE,0x40,
                    EGL10.EGL_SURFACE_TYPE,EGL10.EGL_WINDOW_BIT,
                    EGL10.EGL_RED_SIZE,8,EGL10.EGL_GREEN_SIZE,8,EGL10.EGL_BLUE_SIZE,8,
                    EGL10.EGL_DEPTH_SIZE,16,EGL10.EGL_SAMPLES,samples,EGL10.EGL_NONE)
                val matches=arrayOfNulls<EGLConfig>(1)
                val count=IntArray(1)
                if(!egl.eglChooseConfig(display,attributes,matches,1,count)) return null
                return matches[0]
            }
            choose(4) ?: choose(2) ?: checkNotNull(choose(0))
        }
        preserveEGLContextOnPause=true
        setRenderer(artist)
        renderMode=RENDERMODE_WHEN_DIRTY
    }
    internal fun show(scene:Scene) {
        artist.scene=scene
        requestRender()
    }
}

private class Program(vertex:String,fragment:String) {
    val id=glCreateProgram()
    private val uniforms=mutableMapOf<String,Int>()
    fun loc(name:String)=uniforms.getOrPut(name){ glGetUniformLocation(id,name) }
    fun rgb(name:String,color:Int) {
        glUniform3f(loc(name),(color shr 16 and 255)/255f,(color shr 8 and 255)/255f,(color and 255)/255f)
    }
    init {
        val ok=IntArray(1)
        fun compile(type:Int,src:String) {
            val shader=glCreateShader(type)
            glShaderSource(shader,src)
            glCompileShader(shader)
            glGetShaderiv(shader,GL_COMPILE_STATUS,ok,0)
            check(ok[0]!=0){ glGetShaderInfoLog(shader) }
            glAttachShader(id,shader)
            glDeleteShader(shader)
        }
        compile(GL_VERTEX_SHADER,vertex)
        compile(GL_FRAGMENT_SHADER,fragment)
        glLinkProgram(id)
        glGetProgramiv(id,GL_LINK_STATUS,ok,0)
        check(ok[0]!=0){ glGetProgramInfoLog(id) }
    }
}

private class Geometry(source:Sculpt) {
    private val id=IntArray(1)
    private val count:Int
    init {
        val buffer=source.buffer()
        count=buffer.limit()/11
        glGenBuffers(1,id,0)
        glBindBuffer(GL_ARRAY_BUFFER,id[0])
        glBufferData(GL_ARRAY_BUFFER,buffer.limit()*4,buffer,GL_STATIC_DRAW)
    }
    fun draw(ink: Boolean) {
        glBindBuffer(GL_ARRAY_BUFFER,id[0])
        glVertexAttribPointer(0,3,GL_FLOAT,false,44,0)
        glVertexAttribPointer(1,3,GL_FLOAT,false,44,12)
        glVertexAttribPointer(2,4,GL_FLOAT,false,44,24)
        glVertexAttribPointer(3,1,GL_FLOAT,false,44,40)
        if (ink) glDrawArraysInstanced(GL_TRIANGLES,0,count,2)
        else glDrawArrays(GL_TRIANGLES,0,count)
    }
    fun release()=glDeleteBuffers(1,id,0)
}

private class Diorama(private val context:Context):GLSurfaceView.Renderer {
    @Volatile var scene:Scene?=null
    @Volatile var displayedMap: Field? = null
        private set
    private var screenHeight=0
    private lateinit var sky:Program
    private lateinit var solid:Program
    private lateinit var depth:Program
    private var current:Field?=null
    private var paintedTerrain = false
    private val models=mutableMapOf<Int,Geometry>()
    private val textures=IntArray(5)
    private val shadowBuffer=IntArray(1)
    private val island=Actor(ISLAND,0f,0f)
    private val scenery=Actor(TERRAIN,0f,0f)
    private val floor=Actor(FLOOR,0f,0f)

    override fun onSurfaceCreated(gl:GL10?,config:EGLConfig?) {
        current=null
        displayedMap=null
        models.clear()
        fun raw(id:Int)=context.resources.openRawResource(id).bufferedReader().use { it.readText() }
        val shader=raw(R.raw.scene_vert)
        solid=Program(shader,raw(R.raw.scene_frag))
        depth=Program(shader,raw(R.raw.cast_shadow))
        sky=Program("""#version 300 es
out vec2 uv;
void main(){
    vec2 p=vec2(gl_VertexID==1 ? 2.:0.,gl_VertexID==2 ? 2.:0.);
    uv=vec2(p.x,1.-p.y);
    gl_Position=vec4(p*2.-1.,0.,1.);
}""",raw(R.raw.sunset))

        glGenTextures(textures.size,textures,0)
        for(i in textures.indices) {
            glActiveTexture(GL_TEXTURE0+i)
            glBindTexture(GL_TEXTURE_2D,textures[i])
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR)
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR)
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE)
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE)
        }
        for ((i, resource) in listOf(R.drawable.pigments,R.drawable.woodland,R.drawable.bastions).withIndex()) {
            glActiveTexture(GL_TEXTURE2+i)
            val bitmap=BitmapFactory.decodeResource(context.resources,resource)
            GLUtils.texImage2D(GL_TEXTURE_2D,0,bitmap,0)
            bitmap.recycle()
            glGenerateMipmap(GL_TEXTURE_2D)
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR)
        }
        glActiveTexture(GL_TEXTURE1)
        glTexImage2D(GL_TEXTURE_2D,0,GL_R8,1,1,0,GL_RED,GL_UNSIGNED_BYTE,null)
        glActiveTexture(GL_TEXTURE0)
        glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT24,SHADOW_SIZE,SHADOW_SIZE,0,
            GL_DEPTH_COMPONENT,GL_UNSIGNED_INT,null)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_COMPARE_MODE,GL_COMPARE_REF_TO_TEXTURE)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_COMPARE_FUNC,GL_LEQUAL)
        glGenFramebuffers(1,shadowBuffer,0)
        glBindFramebuffer(GL_FRAMEBUFFER,shadowBuffer[0])
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,textures[0],0)
        glDrawBuffers(1,intArrayOf(GL_NONE),0)
        glReadBuffer(GL_NONE)
        check(glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE)
        glBindFramebuffer(GL_FRAMEBUFFER,0)
        glClearColor(.035f,.055f,.12f,1f)
        glEnable(GL_DEPTH_TEST)
        glDepthFunc(GL_LEQUAL)
    }

    override fun onSurfaceChanged(gl:GL10?,width:Int,height:Int) { screenHeight=height }

    private fun loadLand(field:Field,painted:Boolean) {
        val land=Landscape(field)
        models.remove(TERRAIN)?.release()
        models.remove(FLOOR)?.release()
        models[TERRAIN]=Geometry(Sculpt().apply { land.decorate(this,painted) })
        models[FLOOR]=Geometry(Sculpt().apply {
            joint=10
            quad(v(0,0,-field.headroom),v(0,0,field.height),v(field.width,0,field.height),
                v(field.width,0,-field.headroom),0xffffff)
        })
        glActiveTexture(GL_TEXTURE1)
        val data=ByteBuffer.allocateDirect(land.distance.size*2)
        for(i in land.distance.indices) data.put(land.distance[i]).put(land.contact[i])
        data.position(0)
        glTexImage2D(GL_TEXTURE_2D,0,GL_RG8,land.size,land.size,0,GL_RG,GL_UNSIGNED_BYTE,data)
        current=field
        paintedTerrain=painted
    }

    private fun make(id:Int)=Geometry(Sculpt().apply {
        when {
            id==ISLAND -> island()
            id==DISPLAY -> {
                tube(0,-46,0,45,103,39,0x29315b,16)
                tube(0,-12,0,106,106,5,BRASS,16)
                tube(0,-7,0,106,102,7,STEEL,16)
                tube(0,-2,0,91,91,3,0x435685,16)
                for(i in 0..15) {
                    val a=i*TAU/16
                    group(96*cos(a),0,96*sin(a),1f,-a) {
                        block(0,0,0,5,2,18,SUN or GLOW)
                    }
                }
            }
            id==PAD -> padModel()
            id==PAINTED_PAD -> paintProp(Scenery.FOUNDATION,156f,141f,77f)
            id in PAINTED_BASE until PAINTED_BASE+Tower.entries.size -> paintTower(Tower.entries[id-PAINTED_BASE])
            id==ARROW -> {
                joint=12
                rod(v(0,0,-29),v(0,0,20),3,0x732f20)
                rod(v(0,0,13),v(0,0,34),8,IVORY,0,5)
                block(0,-2,-21,11,4,13,RUBY)
            }
            id==STONE_BALL -> oval(0,0,0,19,19,19,STEEL,8,5)
            id>=CREST -> crest(Branch.entries[(id-CREST)/MAX_UPGRADES],(id-CREST)%MAX_UPGRADES+1)
            id>=HEAD -> turret(Tower.entries[id-HEAD])
            id>=BASE -> towerBase(Tower.entries[(id-BASE)/MAX_LEVEL],(id-BASE)%MAX_LEVEL+1)
            else -> invader(Mob.entries[id-INVADER])
        }
    })

    private fun draw(program:Program,a:Actor) {
        val mesh=models.getOrPut(a.id) { make(a.id) }
        glUniform4f(program.loc("model"),a.x,a.height,a.z,a.size)
        glUniform4f(program.loc("pose"),sin(a.angle),cos(a.angle),a.step,a.recoil)
        if(program===solid) {
            glUniform1f(program.loc("frost"),a.ice)
            glUniform1f(program.loc("hit"),a.hit)
        }
        mesh.draw(program===solid && a.id in INVADER until PAINTED_BASE)
    }

    private fun render(scene:Scene,program:Program) {
        val map=scene.map
        val casting=program===depth
        glUseProgram(program.id)
        glUniform1i(program.loc("casting"),if(casting) 1 else 0)
        glUniform1f(program.loc("clockTime"),scene.time)
        glUniform1i(program.loc("woodland"),3)
        glUniform1i(program.loc("bastions"),4)
        if(map==null) glUniform3f(program.loc("sun"),-440f,-440f,880f)
        else glUniform3f(program.loc("sun"),-65f,-65f,map.height+220)
        if(!casting) {
            val yaw=if(map==null && !scene.gallery) .34f*sin(scene.time*.26f+.8f) else 0f
            val rise=if(map==null) .95f else .78f
            val ground=if(map==null) .34f else 1f
            glUniform4f(program.loc("view"),ground,rise,sin(yaw),cos(yaw))
            // A fine ink silhouette in screen space, independent of camera zoom.
            val thickness = (scene.w * if(scene.gallery) .0022f else .0012f).coerceIn(.85f,3.8f)
            glUniform2f(program.loc("inkStep"),2f*thickness/scene.w,2f*thickness/scene.h)
            glUniform4f(program.loc("lens"),scene.worldW,scene.worldH,scene.scrollX,scene.scrollY)
            glUniform3f(program.loc("camera"),-sin(yaw)*rise,ground,cos(yaw)*rise)
            glUniform1i(program.loc("shade"),0)
            glUniform1i(program.loc("path"),1)
            glUniform1i(program.loc("pigments"),2)
            glUniform1i(program.loc("region"),map?.ordinal ?: -1)
            glUniform1f(program.loc("time"),scene.time)
            glUniform1i(program.loc("night"),if(map==Field.MOON || map==Field.AMETHYST) 1 else 0)
            glUniform1i(program.loc("shore"),map?.shore ?: 0)
            if(map!=null) {
                val colors=map.colors
                program.rgb("road",colors.road)
                program.rgb("grass",colors.grass)
                glUniform2f(program.loc("terrainSize"),map.width,map.height)
                draw(program,floor)
            }
        }
        when {
            scene.gallery -> draw(program,Actor(DISPLAY,0f,0f,angle=scene.time*.19f))
            map==null -> draw(program,island)
            else -> draw(program,scenery)
        }
        for(actor in scene.actors) draw(program,actor)
    }

    override fun onDrawFrame(gl:GL10?) {
        val frame=scene ?: return
        if(frame.map!=null && (current!=frame.map || frame.painted!=paintedTerrain)) loadLand(frame.map,frame.painted)
        for(i in 0..3) glEnableVertexAttribArray(i)
        glBindFramebuffer(GL_FRAMEBUFFER,shadowBuffer[0])
        glViewport(0,0,SHADOW_SIZE,SHADOW_SIZE)
        glClear(GL_DEPTH_BUFFER_BIT)
        render(frame,depth)
        glBindFramebuffer(GL_FRAMEBUFFER,0)
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        val bottom=screenHeight-frame.top-frame.h
        glViewport(frame.left,bottom,frame.w,frame.h)
        glScissor(frame.left,bottom,frame.w,frame.h)
        glEnable(GL_SCISSOR_TEST)
        if(frame.map==null) {
            glDisable(GL_DEPTH_TEST)
            glUseProgram(sky.id)
            glUniform1f(sky.loc("time"),frame.time)
            glUniform1f(sky.loc("aspect"),frame.h.toFloat()/frame.w)
            glDrawArrays(GL_TRIANGLES,0,3)
            glEnable(GL_DEPTH_TEST)
        }
        render(frame,solid)
        glDisable(GL_SCISSOR_TEST)
        displayedMap=frame.map
    }
}
