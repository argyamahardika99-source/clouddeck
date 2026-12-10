package com.fiz.clouddeck

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton

class MainActivity : AppCompatActivity() {
    private lateinit var store: GameStore
    private lateinit var adapter: GameAdapter
    private lateinit var rv: RecyclerView
    private lateinit var emptyHint: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = GameStore(this)

        rv = findViewById(R.id.recycler)
        emptyHint = findViewById(R.id.empty_hint)
        rv.layoutManager = GridLayoutManager(this, 2)
        adapter = GameAdapter(mutableListOf()) { g -> onGameTap(g) }
        rv.adapter = adapter

        findViewById<ExtendedFloatingActionButton>(R.id.fab_add).setOnClickListener {
            startActivity(Intent(this, GameEditorActivity::class.java))
        }

        findViewById<Button>(R.id.btn_accessibility).setOnClickListener {
            Toast.makeText(this, "Cari 'CloudDeck' → aktifkan", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btn_scan).setOnClickListener { scanHosts() }
    }

    override fun onResume() {
        super.onResume()
        val list = store.all()
        adapter.update(list)
        emptyHint.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun onGameTap(g: Game) {
        AlertDialog.Builder(this)
            .setTitle(g.name)
            .setItems(arrayOf("Launch", "Edit", "Hapus")) { _, i ->
                when (i) {
                    0 -> LaunchHelper.launch(this, g)
                    1 -> startActivity(Intent(this, GameEditorActivity::class.java).putExtra("id", g.id))
                    2 -> { store.delete(g.id); onResume() }
                }
            }.show()
    }

    private fun scanHosts() {
        Toast.makeText(this, "Scan LAN...", Toast.LENGTH_SHORT).show()
        HostScanner().scan { hosts ->
            runOnUiThread {
                if (hosts.isEmpty()) {
                    Toast.makeText(this, "Tidak ada host ditemukan", Toast.LENGTH_LONG).show()
                } else {
                    val arr = hosts.map { it.ip + " (" + it.vendor + ")" }.toTypedArray()
                    AlertDialog.Builder(this)
                        .setTitle("Host ditemukan")
                        .setItems(arr) { _, i ->
                            startActivity(Intent(this, GameEditorActivity::class.java)
                                .putExtra("hostIp", hosts[i].ip))
                        }.show()
                }
            }
        }
    }
}

class GameAdapter(
    private val items: MutableList<Game>,
    private val onTap: (Game) -> Unit
) : RecyclerView.Adapter<GameAdapter.VH>() {
    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val name: TextView = v.findViewById(R.id.game_name)
        val plat: TextView = v.findViewById(R.id.game_platform)
        val host: TextView = v.findViewById(R.id.game_host)
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        LayoutInflater.from(parent.context).inflate(R.layout.item_game, parent, false)
    )
    override fun onBindViewHolder(h: VH, position: Int) {
        val g = items[position]
        h.name.text = g.name
        h.plat.text = g.platform.label
        h.host.text = g.hostIp.ifBlank { "—" }
        h.itemView.setOnClickListener { onTap(g) }
    }
    override fun getItemCount() = items.size
    fun update(newItems: List<Game>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}
