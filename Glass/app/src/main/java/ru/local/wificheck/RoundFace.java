package ru.local.wificheck;
import android.content.Context;
import android.graphics.Typeface;

final class RoundFace {
    private static Typeface body,heavy;
    static Typeface get(Context c,boolean strong){
        Typeface cached=strong?heavy:body;
        if(cached!=null)return cached;
        Typeface result=new Typeface.Builder(c.getAssets(),"Nunito.ttf")
            .setFontVariationSettings(strong?"'wght' 1000":"'wght' 740")
            .setWeight(strong?1000:740).build();
        if(result==null)result=Typeface.DEFAULT_BOLD;
        if(strong)heavy=result;else body=result;
        return result;
    }
}
