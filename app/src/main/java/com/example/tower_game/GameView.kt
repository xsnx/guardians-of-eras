package com.example.tower_game

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.RectF
import android.util.Base64
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import androidx.core.content.edit
import kotlin.math.*

enum class Menu { HOME, LANGUAGE, MAPS, NONE, PAUSE, RESTART, OVERWRITE, LOAD, HELP, SELL, CATALOG, ORDERS, SCOUT, GALLERY, UPGRADE, BONUSES }
private val Menu.confirmation get() = this == Menu.RESTART || this == Menu.OVERWRITE || this == Menu.LOAD
data class Shot(val type: Tower, val origin: Point, val ground:Point, val target: Enemy, val impact: Point,
                val radius: Float, var time: Float = 0f, val blast:Float=0f, val beam:Point?=null, val chill:Boolean=false)
data class Pop(val pos: Point, val label: String, val escaped: Boolean, var time: Float = 0f)
private class Hit(val bounds: RectF, val action: () -> Unit)

class GameView(context: Context,private val world:KingdomView) : View(context), Events, GameLabels {
    override var strings = Languages.resources(context)
        private set

    internal fun refreshLanguage() {
        strings = Languages.resources(context)
        art.updateTextLocales(strings)
        hint = ""
        invalidate()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshLanguage()
    }

    private val stage = Stage()
    var skyTime = 0f
        private set
    internal val gallery = Gallery()
    private val prefs = context.getSharedPreferences("guardians", Context.MODE_PRIVATE)
    internal val sounds = Sounds(context).apply { enabled = prefs.getBoolean("sound", true) }
    val art = Art(strings)
    var painted = prefs.getBoolean("painted", true)
        private set

    fun toggleArt() {
        painted = !painted
        prefs.edit { putBoolean("painted", painted) }
        stage.reset()
        menu = Menu.NONE
        message(if (painted) tr(R.string.art_on) else tr(R.string.models_on))
    }
    private fun readBattle(key: String) = runCatching {
        prefs.getString(key,null)?.let { Battle.load(Base64.decode(it,Base64.NO_WRAP)) }
    }.getOrNull()
    private val campaigns = mutableMapOf<String, Battle>().apply {
        for (field in Field.entries) for (mode in Difficulty.entries) {
            val key = mode.saveKey(field)
            readBattle(key)?.takeIf { it.field == field && it.difficulty == mode }?.let { put(key, it) }
        }
        // Early saves used one slot shared by all maps.
        if (isEmpty()) readBattle("battle")?.let { put(it.difficulty.saveKey(it.field), it) }
    }
    private fun lastCampaign(): Battle? {
        val map = Field.entries.find { it.name == prefs.getString("lastMap", null) } ?: return null
        val mode = Difficulty.entries.find { it.name == prefs.getString("lastDifficulty", null) }
            ?: Difficulty.NORMAL
        return campaigns[mode.saveKey(map)]
    }
    var game = (lastCampaign() ?: campaigns.values.firstOrNull() ?: Battle()).also { it.events = this }
        private set
    var chosen = game.field
    var chosenDifficulty = game.difficulty
    fun campaign(field: Field, mode: Difficulty = chosenDifficulty) = campaigns[mode.saveKey(field)]
    private val manualSaves = mutableMapOf<String, ManualSave?>()
    internal fun manualSave(field: Field = game.field, mode: Difficulty = game.difficulty): ManualSave? {
        val key = ManualSave.key(field, mode)
        if (key !in manualSaves) {
            manualSaves[key] = ManualSave.read(prefs.getString(key, null), field, mode)
        }
        return manualSaves[key]
    }

    var justSaved = false
        private set
    private var confirmFrom = Menu.HOME
    // Browsing maps can change the selection without changing the paused battle.
    val targetMap get() = if (confirmFrom == Menu.MAPS) chosen else game.field
    val targetMode get() = if (confirmFrom == Menu.MAPS) chosenDifficulty else game.difficulty
    private var mapsFrom = Menu.HOME
    private var helpFrom = Menu.HOME
    private var languageFrom = Menu.HOME
    var menu = Menu.HOME
        set(value) {
            justSaved = false
            if (value.confirmation) confirmFrom = field
            when (value) {
                Menu.CATALOG -> catalogChoice = blueprint ?: Tower.quickBar[game.era].first()
                Menu.SCOUT -> previewWave = game.wave
                Menu.NONE -> lastFrame = 0L
                Menu.HELP -> helpFrom = field
                Menu.LANGUAGE -> languageFrom = field
                Menu.HOME -> save()
                Menu.PAUSE -> if (running) sounds.silence()
                Menu.MAPS -> if (!field.confirmation) {
                    mapsFrom = field
                    chosen = game.field
                    chosenDifficulty = game.difficulty
                    save()
                }
                else -> Unit
            }
            field = value
        }
    var catalogChoice: Tower = Tower.ARCHER
    var upgradeChoice = Branch.AREA
    var evolutionChoice = Tower.ARCHER
    var showEvolution = false
    var reassignment: Skills? = null

    fun openTraining(erasTab: Boolean) {
        val fort = game.forts.getOrNull(selected) ?: return
        upgradeChoice = fort.branch ?: fort.type.role
        evolutionChoice = fort.type.successor ?: fort.type
        showEvolution = erasTab
        reassignment = null
        menu = Menu.UPGRADE
    }

    fun finishTraining(note: String) {
        reassignment = null
        message(note)
        sounds.play(Sfx.BUILD)
        save()
        menu = Menu.NONE
    }
    var scoutMob: Mob? = null
    var previewWave = game.wave
        set(value) {
            field = value
            scoutMob = null
        }
    var speed = prefs.getInt("speed", 1)
    var selected = -1
    var blueprint: Tower? = null
    var elapsed = 0f
    var hint = ""
        private set
    var flash = 0f
    val shots = mutableListOf<Shot>()
    val pops = mutableListOf<Pop>()
    private var hintTimer = 0f
    private var running = false
    private var lastFrame = 0L
    private var budget = 0f
    private val hits = mutableListOf<Hit>()
    private val mapPreview = RectF()
    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    var h = 820f
        private set
    val top get() = if (game.hasBonuses) 120f else 88f
    val dock get() = h - 222f
    var zoom = 1f
        private set
    var panX = 0f
        private set
    var panY = 0f
        private set
    val mapScaleX get() = zoom * 400f / game.field.width
    val mapScaleY get() = zoom * (dock - top) / game.field.visibleHeight
    val mapOriginY get() = panY+game.field.headroom*mapScaleY

    private fun pan(x: Float, y: Float) {
        panX = x.coerceIn(400f * (1f - zoom), 0f)
        panY = y.coerceIn((dock - top) * (1f - zoom), 0f)
        invalidate()
    }

    fun zoomTo(factor: Float, x: Float = 200f, y: Float = (dock-top)/2) {
        val next = factor.coerceIn(1f, 2.5f)
        val ratio = next / zoom
        zoom = next
        pan(x - (x-panX)*ratio, y - (y-panY)*ratio)
    }

    private fun save(snapshot: ManualSave? = null) {
        prefs.edit {
            putInt("speed", speed)
            val key = game.difficulty.saveKey(game.field)
            if (campaigns[key] === game) {
                val data = snapshot?.encoded ?: Base64.encodeToString(game.save(),Base64.NO_WRAP)
                putString(key, data)
                if (snapshot != null) putString(ManualSave.key(game.field, game.difficulty), data)
                putString("lastMap",game.field.name)
                putString("lastDifficulty",game.difficulty.name)
                remove("battle")
            }
        }
    }

    fun saveManually() {
        if (game.ended || campaign(game.field, game.difficulty) !== game) return
        val snapshot = ManualSave.capture(game)
        val old = manualSave()
        if (menu != Menu.OVERWRITE && old != null && snapshot.encoded != old.encoded) {
            menu = Menu.OVERWRITE
            return
        }
        if (menu == Menu.OVERWRITE) back()
        save(snapshot)
        manualSaves[ManualSave.key(game.field, game.difficulty)] = snapshot
        justSaved = true
        sounds.play(Sfx.BUILD)
    }

    fun loadManually() {
        val snapshot = manualSave(targetMap, targetMode) ?: return
        enterBattle(snapshot.restore())
        message(tr(R.string.loaded_wave, game.wave))
    }

    fun active(value: Boolean) {
        running = value
        lastFrame = 0
        if (!value) {
            sounds.silence()
            if (game.phase == Phase.FIGHT && menu == Menu.NONE) menu = Menu.PAUSE
            save()
        }
        invalidate()
    }

    fun toggleSound() {
        sounds.enabled = !sounds.enabled
        prefs.edit { putBoolean("sound", sounds.enabled) }
        if (sounds.enabled) sounds.play(Sfx.BUILD)
    }

    fun chooseBonus(choice: Discovery) {
        if (game.phase != Phase.DISCOVER) return
        game.research(choice)
        save()
        val total = game.bonusTotal(choice)
        message(when (choice) {
            Discovery.POWER -> tr(R.string.power_notice, total)
            Discovery.RANGE -> tr(R.string.range_notice, total)
            Discovery.GOLD -> tr(R.string.gold_notice, choice.immediateCoins, total)
        })
        sounds.play(Sfx.BUILD)
    }

    fun clearSelection() {
        selected = -1
        blueprint = null
        hint = ""
    }

    fun play(field: Field, restart: Boolean = false, mode: Difficulty = chosenDifficulty) {
        val previous = campaign(field, mode)
        enterBattle(if (restart || previous == null || previous.ended) Battle(field, mode) else previous)
    }

    private fun enterBattle(battle: Battle) {
        game = battle
        chosen = game.field
        chosenDifficulty = game.difficulty
        game.events = this
        stage.reset()
        campaigns[game.difficulty.saveKey(game.field)] = game
        zoomTo(1f)
        clearSelection()
        menu = Menu.NONE
        shots.clear()
        pops.clear()
        flash = 0f
        budget = 0f
        save()
    }

    fun back(): Boolean {
        when {
            menu == Menu.HOME -> return false
            menu == Menu.GALLERY -> menu = Menu.HOME
            menu == Menu.MAPS -> menu = mapsFrom
            menu == Menu.HELP -> menu = helpFrom
            menu == Menu.LANGUAGE -> menu = languageFrom
            menu.confirmation -> menu = confirmFrom
            menu == Menu.UPGRADE && reassignment != null -> reassignment = null
            menu == Menu.SCOUT && scoutMob != null -> scoutMob = null
            menu != Menu.NONE -> menu = Menu.NONE
            selected >= 0 || blueprint != null -> clearSelection()
            game.phase == Phase.FIGHT || game.phase == Phase.READY -> menu = Menu.PAUSE
            else -> menu = Menu.HOME
        }
        invalidate()
        return true
    }

    fun message(s: String) {
        hint = s
        hintTimer = 2.4f
    }

    fun choose(type: Tower) {
        when {
            type.era > game.era -> message(tr(R.string.locked_tower, type.title, type.unlockWave))
            game.coins < type.cost -> message(tr(R.string.short_coins, type.cost - game.coins))
            selected >= 0 -> place(selected, type)
            else -> {
                hint = ""
                blueprint = if (type == blueprint) null else type
            }
        }
    }

    private fun place(slot: Int, type: Tower) {
        if (game.build(slot, type)) {
            sounds.play(Sfx.BUILD)
            clearSelection()
        }
    }

    fun pad(slot: Int) {
        val plan = blueprint
        if (plan != null && game.forts[slot] == null) {
            place(slot, plan)
        } else {
            hint = ""
            blueprint = null
            selected = if (slot == selected) -1 else slot
        }
    }

    override fun strike(fort: Fort, from: Point, enemy: Enemy) {
        val primary = from === fort.pos
        if (primary) {
            stage.aim(fort,enemy,elapsed)
            val electric = fort.type.era >= 2 || fort.type == Tower.FROST
            val pan = (panX + from.x * mapScaleX) / 200f - 1f
            sounds.play(if (electric) Sfx.SPARK else Sfx.BOLT, pan)
        }
        val source = when {
            fort.type == Tower.PULSE -> from
            primary && painted -> fort.emitter()
            primary -> Point(from.x, from.y - 117f)
            else -> Point(from.x, from.y - 35f)
        }
        val reach=game.range(fort)
        shots.add(Shot(fort.type,source,from,enemy,enemy.pos,reach.toFloat(),
            blast=if(primary) fort.blast else 0f,
            beam=if(primary && fort.pierce>0) fort.beamEnd(enemy.pos,reach) else null,
            chill=fort.slow>0))
    }

    override fun removed(enemy: Enemy, escaped: Boolean) {
        if (escaped) {
            sounds.play(Sfx.ALARM)
            flash = .32f
        }
        val s = if (escaped) "−${enemy.kind.loss}" else "+${game.bounty(enemy.kind)}"
        pops.add(Pop(enemy.pos, s, escaped))
    }

    private fun advance(dt: Float) {
        elapsed += dt
        hintTimer -= dt
        if (hintTimer <= 0) hint = ""
        flash = max(0f, flash - dt)
        shots.removeAll { it.time += dt; it.time > .24f }
        pops.removeAll { it.time += dt; it.time > .64f }
        if (game.phase != Phase.FIGHT) return
        budget += dt * speed
        val step = 1f / 60
        while (budget >= step) {
            game.tick(step)
            budget -= step
            if (game.phase != Phase.FIGHT) {
                // A fatal breach already triggered its alarm in removed().
                if (game.phase != Phase.LOST) sounds.play(Sfx.ADVANCE)
                clearSelection()
                if (game.phase == Phase.READY) message(rewardLabel(game))
                save()
                break
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = System.nanoTime()
        val dt = if (running && lastFrame!=0L) ((now-lastFrame)/1e9f).coerceIn(0f,.1f) else 0f
        val mapReady = world.displayedMap == game.field
        if (menu == Menu.NONE && mapReady) advance(dt)
        if (menu == Menu.HOME || menu == Menu.GALLERY) skyTime += dt
        lastFrame = now
        val w = width - paddingLeft - paddingRight
        val heightAvailable = height - paddingTop - paddingBottom
        if (w <= 0 || heightAvailable <= 0) return
        scale = min(w/400f, heightAvailable/735f)
        h = min(942f, heightAvailable/scale)
        panY = panY.coerceIn((dock-top)*(1f-zoom), 0f)
        offsetX = paddingLeft + (w - scale*400)/2
        offsetY = paddingTop + (heightAvailable - scale*h)/2
        if (offsetX>0f || offsetY>0f || paddingRight>0 || paddingBottom>0) {
            canvas.save()
            canvas.clipOutRect(offsetX,offsetY,offsetX+400*scale,offsetY+h*scale)
            canvas.drawColor(INK)
            canvas.restore()
        }
        canvas.save()
        canvas.translate(offsetX,offsetY)
        canvas.scale(scale,scale)
        canvas.clipRect(0f,0f,400f,h)
        art.c = canvas
        hits.clear()
        val background = when {
            menu.confirmation -> confirmFrom
            menu == Menu.LANGUAGE -> languageFrom
            menu == Menu.HELP -> helpFrom
            else -> menu
        }
        when {
            menu == Menu.GALLERY -> {
                if (!gallery.illustrated) {
                    val tall=377f*h/400f
                    world.show(Scene(null,skyTime,offsetX.roundToInt(),offsetY.roundToInt(),
                        (400*scale).roundToInt(),(h*scale).roundToInt(),377f,tall,
                        188.5f,tall*.60f+3*sin(skyTime*2),gallery.models(skyTime),true))
                }
                drawGallery()
            }
            background == Menu.HOME -> {
                if (!painted) {
                    val distance = 623f + 15*sin(skyTime*.39f)
                    val tall=distance*h/400f
                    world.show(Scene(null,skyTime,offsetX.roundToInt(),offsetY.roundToInt(),
                        (400*scale).roundToInt(),(h*scale).roundToInt(),distance,tall,
                        distance/2,tall*.568f+5*sin(skyTime*1.1f),emptyList()))
                }
                drawHome()
            }
            background == Menu.MAPS -> drawMaps()
            else -> {
                world.show(Scene(game.field,elapsed,offsetX.roundToInt(),(offsetY+top*scale).roundToInt(),
                    (400*scale).roundToInt(),((dock-top)*scale).roundToInt(),
                    game.field.width/zoom,game.field.visibleHeight/zoom,panX/mapScaleX,mapOriginY/mapScaleY,
                    stage.actors(game,elapsed,shots,painted),painted=painted))
                if (mapReady) {
                    drawMap()
                } else {
                    // The GL thread may still be building the new landscape.
                    mapPreview.set(0f, top, 400f, dock)
                    art.landscape(game.field, mapPreview)
                    art.box(100f,dock-53f,200f,36f,14f,NAVY,INK,GOLD)
                    art.text(tr(R.string.loading_map),200f,dock-35f,15f,GOLD)
                    if (running) postInvalidateOnAnimation()
                }
                drawHeader()
                drawDock()
                if (!mapReady) hits.clear()
            }
        }
        if (menu != Menu.HOME && menu != Menu.MAPS && menu != Menu.GALLERY &&
            (menu != Menu.NONE || (game.phase != Phase.READY && game.phase != Phase.FIGHT))) {
            hits.clear()
            drawMenu()
        }
        canvas.restore()
        if (running && (menu == Menu.HOME || menu == Menu.GALLERY && !gallery.illustrated)) postInvalidateDelayed(24)
        if (running && menu == Menu.NONE) {
            if (game.phase == Phase.FIGHT || shots.isNotEmpty() || pops.isNotEmpty()) postInvalidateOnAnimation()
            else if (game.phase == Phase.READY) postInvalidateDelayed(28)
        }
    }

    fun hit(x: Float, y: Float, w: Float, height: Float, action: () -> Unit) {
        hits.add(Hit(RectF(x,y,x+w,y+height),action))
    }

    private var downX = 0f
    private var downY = 0f
    private var startPanX = 0f
    private var startPanY = 0f
    private var onMap = false
    private var dragged = false
    private var multiTouch = false
    private val pinch = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            zoomTo(zoom * detector.scaleFactor, (detector.focusX-offsetX)/scale,
                (detector.focusY-offsetY)/scale-top)
            return true
        }
    }).apply { isQuickScaleEnabled = false }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = (event.x - offsetX)/scale
        val y = (event.y - offsetY)/scale
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            if (menu == Menu.GALLERY) gallery.grab(x,skyTime)
            downX = x
            downY = y
            startPanX = panX
            startPanY = panY
            multiTouch = false
            dragged = false
            onMap = y in top..dock && menu == Menu.NONE &&
                (game.phase == Phase.READY || game.phase == Phase.FIGHT)
        }
        if (event.pointerCount > 1) multiTouch = true
        if (onMap) pinch.onTouchEvent(event)
        if (multiTouch) return true
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> if(menu==Menu.GALLERY && !gallery.illustrated && downY in 110f..h-165) {
                gallery.turn(x,skyTime)
                dragged=true
                invalidate()
            } else if (onMap && zoom > 1f) {
                if (hypot(downX-x, downY-y) > 5f) dragged = true
                if (dragged) pan(startPanX+x-downX, startPanY+y-downY)
            }
            MotionEvent.ACTION_UP -> {
                if (dragged || hypot(downX-x, downY-y) > 24f) return true
                val hit = hits.lastOrNull { it.bounds.contains(x,y) } ?: return true
                hit.action()
                hits.clear()
                invalidate()
            }
        }
        return true
    }
}
