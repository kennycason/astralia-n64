package game.astra

import com.kengine.assets.EmptyPortableAssetCatalog
import com.kengine.assets.PortableAssetCatalog
import com.kengine.assets.PortableSpriteSheetAsset
import com.kengine.render.RenderAssetId
import com.kengine.render.RenderContext
import com.kengine.render.drawStar

private const val TILE = 24
private const val SHEET = "gear"
private val gearId = RenderAssetId.sprite(SHEET)

internal object AstraArt : PortableAssetCatalog by EmptyPortableAssetCatalog {
    override val spriteSheets = listOf(
        PortableSpriteSheetAsset("dawn","assets/dawn.png",36,32,4),
        PortableSpriteSheetAsset(SHEET,"assets/gear.png",TILE,TILE,6),
        PortableSpriteSheetAsset("instruments","assets/instruments.png",56,56,3),
        PortableSpriteSheetAsset("petals","assets/petals.png",12,12,5),
        PortableSpriteSheetAsset("skulls","assets/skulls.png",9,7,2)
    )
}

// Each pickup is one bit in Gear. The atlas follows those bits, not menu order.
internal fun RenderContext.gearIcon(gear: Int, x: Int, y: Int, scale: Int = 1) {
    val size = TILE*scale
    drawSprite(gearId,x-size/2,y-size/2,size,size,frame=gear.countTrailingZeroBits())
}

internal fun RenderContext.itemIcon(item: Item, x: Int, y: Int, tint: Int) {
    drawTriangle(x-33,y,x,y-27,x+33,y,PANEL)
    drawTriangle(x-33,y,x,y+27,x+33,y,PANEL)
    drawStar(x-44,y,3,tint)
    drawStar(x+44,y,3,tint)
    when (item) {
        Item.HOLY -> {
            nimbus(x,y,20,GOLD)
            for (s in -1..1 step 2) {
                drawTriangle(x,y+12,x+27*s,y-16,x+8*s,y+5,MINT)
                drawTriangle(x,y+6,x+23*s,y-20,x+8*s,y-8,PALE)
            }
            drawStar(x,y,15,GOLD)
            drawStar(x,y,8,PALE)
        }
        Item.PULSE -> {
            for (i in 0..2) fillRect(x-21+i*4,y-5+i*5,19,2,tint)
            drawStar(x+8,y,11,PALE)
            fillRect(x+6,y-2,5,5,tint)
        }
        Item.PRISM -> {
            drawTriangle(x,y-18,x-16,y+11,x+16,y+11,tint)
            drawTriangle(x,y-12,x-11,y+8,x+11,y+8,PANEL)
            fillRect(x-23,y,21,2,PALE)
            for (i in -1..1) drawTriangle(x,y,x+21,y+i*10-2,x+21,y+i*10+2,
                if (i < 0) PINK else if (i == 0) GOLD else MINT)
        }
        Item.ORBIT -> for (i in -1..1) {
            drawTriangle(x-19,y,x+11,y+i*12-1,x+11,y+i*12+2,tint)
            drawStar(x+12,y+i*12,5,PALE)
        }
        Item.PLUME -> {
            for (s in -1..1 step 2) for (i in 0..2) {
                drawTriangle(x+4*s,y+i*5,x+(23-4*i)*s,y-15+i*9,x+4*s,y+i*5+4,tint)
            }
            drawStar(x,y,13,PALE)
        }
        Item.BLOOM -> {
            for (i in 0..31 step 4) {
                val u = x+wave[i]/14
                val v = y+wave[(i+8) and 31]/14
                drawTriangle(x,y,u-(v-y)/4,v+(u-x)/4,u+(v-y)/4,v-(u-x)/4,tint)
            }
            drawStar(x,y,6,GOLD)
        }
        Item.FROST -> {
            for (i in -6..6) {
                fillRect(x+2*i,y+2*i,3,3,MINT)
                fillRect(x+2*i,y-2*i,3,3,MINT)
            }
            drawStar(x+1,y+1,17,PALE)
        }
        else -> gearIcon(item.gear,x,y,2)
    }
}
