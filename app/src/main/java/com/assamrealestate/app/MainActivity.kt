package com.assamrealestate.app

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var adapter: PropertyAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        toolbar = findViewById(R.id.topAppBar)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        recyclerView = findViewById(R.id.propertyRecyclerView)
        bottomNav = findViewById(R.id.bottomNav)

        // Clean Real Estate Theme Colors (Light Background + Deep Green Header)
        toolbar.setBackgroundColor(Color.parseColor("#0F766E"))
        toolbar.setTitleTextColor(Color.WHITE)
        swipeRefresh.setBackgroundColor(Color.parseColor("#F1F5F9"))
        recyclerView.setBackgroundColor(Color.parseColor("#F1F5F9"))
        recyclerView.setPadding(0, 12, 0, 24)
        recyclerView.clipToPadding = false
        bottomNav.setBackgroundColor(Color.WHITE)

        setSupportActionBar(toolbar)
        supportActionBar?.title = "Assam Real Estate"

        adapter = PropertyAdapter(emptyList()) { item ->
            // Property ক্লিক কৰিলে Details দেখুৱাব (Toast নহয়, Dialog হিচাপে)
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(item.title)
                .setMessage(
                    "Price: ${item.price.ifBlank { "Contact for price" }}\n" +
                    "Location: ${item.location}\n" +
                    "Type: ${item.type.ifBlank { "Property" }}"
                )
                .setPositiveButton("Close", null)
                .show()
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        swipeRefresh.setOnRefreshListener {
            loadData()
        }

        setupDefaultBottomNav()
        loadData()
    }

    private fun setupDefaultBottomNav() {
        val menu: Menu = bottomNav.menu
        menu.clear()

        menu.add(Menu.NONE, R.id.nav_home, 0, "Home")
            .setIcon(android.R.drawable.ic_menu_view)
        menu.add(Menu.NONE, R.id.nav_saved, 1, "Saved")
            .setIcon(android.R.drawable.btn_star_big_off)
        menu.add(Menu.NONE, R.id.nav_inquiries, 2, "Inquiries")
            .setIcon(android.R.drawable.ic_dialog_email)
        menu.add(Menu.NONE, R.id.nav_profile, 3, "Profile")
            .setIcon(android.R.drawable.ic_menu_myplaces)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    recyclerView.visibility = View.VISIBLE
                    supportActionBar?.title = "Assam Real Estate"
                    true
                }
                R.id.nav_saved -> {
                    supportActionBar?.title = "Saved Properties"
                    true
                }
                R.id.nav_inquiries -> {
                    supportActionBar?.title = "Inquiries"
                    true
                }
                R.id.nav_profile -> {
                    supportActionBar?.title = "Profile & Account"
                    true
                }
                else -> true
            }
        }
    }

    private fun loadData() {
        swipeRefresh.isRefreshing = true

        FirebaseSyncManager.observeBranding(
            onUpdate = { appName, primaryColor ->
                supportActionBar?.title = appName
                primaryColor?.let { hex ->
                    runCatching {
                        val color = Color.parseColor(hex)
                        toolbar.setBackgroundColor(color)
                    }
                }
            },
            onError = { /* keep default branding */ }
        )

        FirebaseSyncManager.observeProperties(
            onUpdate = { items ->
                adapter.updateItems(items)
                swipeRefresh.isRefreshing = false
            },
            onError = { err ->
                swipeRefresh.isRefreshing = false
                Toast.makeText(this, "Sync error: $err", Toast.LENGTH_SHORT).show()
            }
        )

        FirebaseSyncManager.observeCustomTabs(
            onUpdate = { tabs ->
                if (tabs.isNotEmpty()) {
                    val menu = bottomNav.menu
                    menu.clear()
                    tabs.take(5).forEachIndexed { index, tab ->
                        val itemId = when (index) {
                            0 -> R.id.nav_home
                            1 -> R.id.nav_saved
                            2 -> R.id.nav_inquiries
                            3 -> R.id.nav_profile
                            else -> View.generateViewId()
                        }
                        val iconRes = when (index) {
                            0 -> android.R.drawable.ic_menu_view
                            1 -> android.R.drawable.btn_star_big_off
                            2 -> android.R.drawable.ic_dialog_email
                            3 -> android.R.drawable.ic_menu_myplaces
                            else -> android.R.drawable.ic_menu_info_details
                        }
                        menu.add(Menu.NONE, itemId, index, tab.title)
                            .setIcon(iconRes)
                    }
                }
            },
            onError = { /* keep default tabs */ }
        )
    }

    private class PropertyAdapter(
        private var items: List<PropertyItem>,
        private val onClick: (PropertyItem) -> Unit
    ) : RecyclerView.Adapter<PropertyAdapter.ViewHolder>() {

        class ViewHolder(
            val root: LinearLayout,
            val title: TextView,
            val price: TextView,
            val location: TextView,
            val badge: TextView
        ) : RecyclerView.ViewHolder(root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val ctx = parent.context
            val density = ctx.resources.displayMetrics.density
            fun dp(v: Int): Int = (v * density).toInt()

            // Outer Container (White Card with Rounded Corners & Border)
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(14).toFloat()
                    setColor(Color.WHITE)
                    setStroke(dp(1), Color.parseColor("#E2E8F0"))
                }
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(dp(14), dp(8), dp(14), dp(8))
                }
                elevation = dp(2).toFloat()
            }

            // Badge (Property Type)
            val badgeView = TextView(ctx).apply {
                textSize = 11f
                setTextColor(Color.parseColor("#0F766E"))
                setTypeface(null, Typeface.BOLD)
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = GradientDrawable().apply {
                    cornerRadius = dp(20).toFloat()
                    setColor(Color.parseColor("#CCFBF1"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(8)
                }
            }

            // Title
            val titleView = TextView(ctx).apply {
                textSize = 17f
                setTextColor(Color.parseColor("#0F172A"))
                setTypeface(null, Typeface.BOLD)
            }

            // Location
            val locationView = TextView(ctx).apply {
                textSize = 13f
                setTextColor(Color.parseColor("#475569"))
                setPadding(0, dp(4), 0, dp(8))
            }

            // Price Row
            val priceView = TextView(ctx).apply {
                textSize = 16f
                setTextColor(Color.parseColor("#0F766E"))
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.START
            }

            card.addView(badgeView)
            card.addView(titleView)
            card.addView(locationView)
            card.addView(priceView)

            return ViewHolder(card, titleView, priceView, locationView, badgeView)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.badge.text = if (item.type.isNotBlank()) item.type.uppercase() else "PROPERTY"
            holder.title.text = item.title.ifBlank { "Assam Property Listing" }
            holder.location.text = "📍 ${item.location.ifBlank { "Assam" }}"
            holder.price.text = if (item.price.isNotBlank()) item.price else "Price on request"

            holder.root.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size

        fun updateItems(newItems: List<PropertyItem>) {
            items = newItems
            notifyDataSetChanged()
        }
    }
}
