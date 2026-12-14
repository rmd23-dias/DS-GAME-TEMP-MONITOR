package com.dsgame.tempmonitor

import android.Manifest
import android.app.Activity
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*
import kotlin.math.max

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var battery: TextView
    private lateinit var voltage: TextView
    private lateinit var ram: TextView
    private lateinit var thermal: TextView
    private lateinit var status: TextView
    private lateinit var graph: HistoryGraph
    private val samples = mutableListOf<Float>()
    private val handler=Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("monitor", MODE_PRIVATE) }
    private val refresh=object:Runnable{
        override fun run(){ render();handler.postDelayed(this,2000) }
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        window.statusBarColor=0xFF10131A.toInt()
        window.navigationBarColor=0xFF10131A.toInt()
        buildUi()
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),10)
        handler.post(refresh)
    }
    private fun buildUi(){
        root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(22,24,22,18);setBackgroundColor(0xFF10131A.toInt())}
        val scroll=ScrollView(this)
        val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        val title=TextView(this).apply{text="DS GAME TEMP MONITOR";textSize=22f;setTextColor(0xFFFFFFFF.toInt());gravity=Gravity.CENTER;setPadding(0,8,0,4)}
        val sub=TextView(this).apply{text="Pemantauan perangkat • update 2 detik";textSize=12f;setTextColor(0xFF9AA7B8.toInt());gravity=Gravity.CENTER;setPadding(0,0,0,20)}
        content.addView(title);content.addView(sub)
        battery=metric(content,"SUHU BATERAI","Membaca…")
        voltage=metric(content,"BATERAI / TEGANGAN","Membaca…")
        ram=metric(content,"PENGGUNAAN RAM","Membaca…")
        thermal=metric(content,"STATUS TERMAL ANDROID","Membaca…")
        val graphTitle=TextView(this).apply{text="RIWAYAT SUHU BATERAI";textSize=14f;setTextColor(0xFFFFFFFF.toInt());setPadding(4,18,4,8)}
        content.addView(graphTitle)
        graph=HistoryGraph(this);content.addView(graph,LinearLayout.LayoutParams(-1,190))
        status=TextView(this).apply{text="Pemantauan belum dimulai";textSize=12f;setTextColor(0xFF9AA7B8.toInt());setPadding(4,12,4,10)}
        content.addView(status)
        val start=Button(this).apply{text="MULAI PEMANTAUAN";setOnClickListener{startMonitor()}}
        content.addView(start)
        val stop=Button(this).apply{text="HENTIKAN";setOnClickListener{stopService(Intent(this@MainActivity,MonitorService::class.java));status.text="Pemantauan dihentikan"}}
        content.addView(stop)
        val disclaimer=TextView(this).apply{text="Catatan: Android tidak selalu membuka suhu CPU/GPU dalam °C. Aplikasi menampilkan status termal sistem bila tersedia dan tidak mengarang nilai sensor.";textSize=11f;setTextColor(0xFF9AA7B8.toInt());setPadding(4,14,4,24)}
        content.addView(disclaimer)
        scroll.addView(content);root.addView(scroll);setContentView(root)
    }
    private fun metric(parent:LinearLayout,label:String,initial:String):TextView{
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(16,12,16,12);setBackgroundColor(0xFF1B2230.toInt());}
        val l=TextView(this).apply{text=label;textSize=11f;setTextColor(0xFF91A0B5.toInt())}
        val v=TextView(this).apply{text=initial;textSize=24f;setTextColor(0xFFFFFFFF.toInt());setPadding(0,4,0,0)}
        box.addView(l);box.addView(v);parent.addView(box,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=9})
        return v
    }
    private fun startMonitor(){
        if(Build.VERSION.SDK_INT>=26) startForegroundService(Intent(this,MonitorService::class.java))
        else startService(Intent(this,MonitorService::class.java))
        status.text="Pemantauan aktif • berjalan saat DeX digunakan"
    }
    private fun render(){
        val t=prefs.getInt("battery_temp",-1)
        val v=prefs.getInt("voltage",-1)
        val b=prefs.getInt("battery",-1)
        val r=prefs.getInt("ram",-1)
        val th=prefs.getInt("thermal",-1)
        battery.text=if(t>=0) String.format("%.1f °C",t/10f) else "Tidak tersedia"
        voltage.text=(if(b>=0) "$b%" else "N/A")+"  •  "+(if(v>=0) String.format("%.2f V",v/1000f) else "N/A")
        ram.text=if(r>=0) "$r% terpakai" else "Tidak tersedia"
        thermal.text=when(th){0->"Normal";1->"Ringan";2->"Sedang";3->"Berat";4->"Kritis";5->"Darurat";6->"Mati";else->"Tidak tersedia"}
        if(t>=0){samples.add(t/10f);if(samples.size>60)samples.removeAt(0);graph.setValues(samples)
            if(t>=450) status.text="PERINGATAN: suhu baterai tinggi!"
            else if(prefs.getLong("updated",0L)>0) status.text="Pemantauan aktif • data diperbarui setiap 2 detik"
        }
    }
    override fun onDestroy(){handler.removeCallbacks(refresh);super.onDestroy()}
}
class HistoryGraph(context:Context):View(context){
    private val values= mutableListOf<Float>()
    private val line=Paint(3).apply{color=0xFF45B7FF.toInt();strokeWidth=4f;style=Paint.Style.STROKE}
    private val grid=Paint(3).apply{color=0xFF354052.toInt();strokeWidth=1f}
    fun setValues(v:List<Float>){values.clear();values.addAll(v);invalidate()}
    override fun onDraw(c:Canvas){
        super.onDraw(c);val w=width.toFloat();val h=height.toFloat()
        for(i in 0..3)c.drawLine(0f,h*i/3f,w,h*i/3f,grid)
        if(values.size<2)return
        val minV=max(0f,values.minOrNull()!!-2f);val maxV=max(minV+5f,values.maxOrNull()!!+2f)
        val path=android.graphics.Path()
        values.forEachIndexed{i,x->val px=i.toFloat()/(values.size-1)*w;val py=h-(x-minV)/(maxV-minV)*h;if(i==0)path.moveTo(px,py)else path.lineTo(px,py)}
        c.drawPath(path,line)
    }
}
