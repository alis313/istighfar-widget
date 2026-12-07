package com.example.istighfarwidget

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(this, "ویجت را از لیست ویجت‌های صفحه اصلی اضافه کنید", Toast.LENGTH_LONG).show()
        finish()
    }
}
