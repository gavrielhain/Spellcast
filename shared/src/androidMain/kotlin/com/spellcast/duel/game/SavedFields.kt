package com.spellcast.duel.game

import org.json.JSONArray
import org.json.JSONObject
import java.lang.reflect.Field
import java.lang.reflect.Modifier

/**
 * The changing fields of a wizard, a boss's brain or its mechanic, by name, read with reflection.
 * The browser has none: there the same list is a generated file (see SavedFieldsTest).
 */
internal object SavedFields {
    /** Fields of [obj]'s class and its superclasses (a boss's mechanic: up to [BossMech]). */
    internal fun fields(obj: Any, only: Set<String>? = null): List<Field> {
        val base = if (obj is BossMech) BossMech::class.java else obj.javaClass
        val out = ArrayList<Field>()
        var c: Class<*>? = obj.javaClass
        while (c != null) {
            for (f in c.declaredFields) {
                if (Modifier.isStatic(f.modifiers) || f.isSynthetic) continue
                if (keep(f) && (only == null || f.name in only)) out.add(f)
            }
            if (c == base) break
            c = c.superclass
        }
        return out
    }

    private fun keep(f: Field): Boolean {
        val t = f.type
        val final = Modifier.isFinal(f.modifiers)
        return when {
            t == java.lang.Float.TYPE || t == Integer.TYPE || t == java.lang.Boolean.TYPE -> !final
            t == FloatArray::class.java || t == IntArray::class.java || t == BooleanArray::class.java -> true
            t.isEnum -> !final
            else -> false
        }
    }

    /** Names are class-qualified, so a subclass field never clashes with one of its parent's. */
    internal fun key(f: Field) = f.declaringClass.simpleName + "." + f.name

    fun of(obj: Any, only: Set<String>? = null): JSONObject {
        val o = JSONObject()
        for (f in fields(obj, only)) {
            f.isAccessible = true
            val v = f.get(obj)
            o.put(key(f), when (v) {
                null -> JSONObject.NULL
                is Float -> if (v.isFinite()) v.toDouble() else 0.0
                is Int, is Boolean -> v
                is Enum<*> -> v.name
                is FloatArray -> JSONArray().apply { v.forEach { put(if (it.isFinite()) it.toDouble() else 0.0) } }
                is IntArray -> JSONArray().apply { v.forEach { put(it) } }
                is BooleanArray -> JSONArray().apply { v.forEach { put(it) } }
                else -> continue
            })
        }
        return o
    }

    @Suppress("UNCHECKED_CAST")
    fun put(obj: Any, o: JSONObject?, only: Set<String>? = null) {
        o ?: return
        for (f in fields(obj, only)) {
            val k = key(f)
            if (!o.has(k)) continue
            f.isAccessible = true
            val t = f.type
            runCatching {
                when {
                    t == java.lang.Float.TYPE -> f.setFloat(obj, o.getDouble(k).toFloat())
                    t == Integer.TYPE -> f.setInt(obj, o.getInt(k))
                    t == java.lang.Boolean.TYPE -> f.setBoolean(obj, o.getBoolean(k))
                    t.isEnum -> f.set(obj, if (o.isNull(k)) null else (t.enumConstants as Array<Enum<*>>).firstOrNull { it.name == o.getString(k) } ?: return@runCatching)
                    t == FloatArray::class.java -> {
                        val a = o.getJSONArray(k); val dst = f.get(obj) as FloatArray
                        for (i in 0 until minOf(a.length(), dst.size)) dst[i] = a.getDouble(i).toFloat()
                    }
                    t == IntArray::class.java -> {
                        val a = o.getJSONArray(k); val dst = f.get(obj) as IntArray
                        for (i in 0 until minOf(a.length(), dst.size)) dst[i] = a.getInt(i)
                    }
                    t == BooleanArray::class.java -> {
                        val a = o.getJSONArray(k); val dst = f.get(obj) as BooleanArray
                        for (i in 0 until minOf(a.length(), dst.size)) dst[i] = a.getBoolean(i)
                    }
                }
            }
        }
    }
}
