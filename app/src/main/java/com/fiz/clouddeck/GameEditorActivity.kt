package com.fiz.clouddeck

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class GameEditorActivity : AppCompatActivity() {
    private lateinit var store: GameStore
    private var existing: Game? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game_editor)
        store = GameStore(this)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val nameEt = findViewById<EditText>(R.id.et_name)
        val sp = findViewById<Spinner>(R.id.sp_platform)
        val pkgEt = findViewById<EditText>(R.id.et_package)
        val actEt = findViewById<EditText>(R.id.et_activity)
        val hostEt = findViewById<EditText>(R.id.et_host)
        val saveBtn = findViewById<Button>(R.id.btn_save)
        val delBtn = findViewById<Button>(R.id.btn_delete)

        val ad = ArrayAdapter(this, android.R.layout.simple_spinner_item,
            Platform.values().map { it.label })
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        sp.adapter = ad

        intent.getStringExtra("id")?.let { id ->
            existing = store.get(id)
            existing?.let { g ->
                nameEt.setText(g.name)
                sp.setSelection(Platform.values().indexOf(g.platform).coerceAtLeast(0))
                pkgEt.setText(g.packageName)
                actEt.setText(g.activityClass)
                hostEt.setText(g.hostIp)
                delBtn.visibility = View.VISIBLE
                title = "Edit Game"
            }
        } ?: run {
            title = "Tambah Game"
            intent.getStringExtra("hostIp")?.let { hostEt.setText(it) }
        }

        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pkgEt.text.isNullOrBlank()) {
                    val pl = Platform.values()[pos]
                    pkgEt.setText(pl.defaultPackage)
                    actEt.setText(pl.defaultActivity)
                }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        saveBtn.setOnClickListener {
            val name = nameEt.text.toString().trim()
            if (name.isBlank()) {
                Toast.makeText(this, "Nama wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val pl = Platform.values()[sp.selectedItemPosition]
            val g = existing?.copy(
                name = name, platform = pl,
                packageName = pkgEt.text.toString().trim(),
                activityClass = actEt.text.toString().trim(),
                hostIp = hostEt.text.toString().trim()
            ) ?: Game(
                name = name, platform = pl,
                packageName = pkgEt.text.toString().trim(),
                activityClass = actEt.text.toString().trim(),
                hostIp = hostEt.text.toString().trim()
            )
            if (existing == null) store.add(g) else store.update(g)
            finish()
        }

        delBtn.setOnClickListener { existing?.let { store.delete(it.id); finish() } }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
