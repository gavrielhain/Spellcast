package java.util.concurrent

// The page has one thread, so the plain collections are safe.
class ConcurrentHashMap<K, V> private constructor(private val m: MutableMap<K, V>) : MutableMap<K, V> by m {
    constructor() : this(HashMap())
    companion object { fun <T> newKeySet(): MutableSet<T> = HashSet() }
}

/** Safe to change while it is being read, as in Java. */
class CopyOnWriteArrayList<T> : AbstractMutableList<T>() {
    private var a: List<T> = emptyList()
    override val size get() = a.size
    override fun get(index: Int) = a[index]
    override fun add(index: Int, element: T) { a = a.toMutableList().also { it.add(index, element) } }
    override fun removeAt(index: Int): T { val v = a[index]; a = a.toMutableList().also { it.removeAt(index) }; return v }
    override fun set(index: Int, element: T): T { val v = a[index]; a = a.toMutableList().also { it[index] = element }; return v }
    override fun iterator(): MutableIterator<T> { val i = a.iterator(); return object : MutableIterator<T> { override fun hasNext() = i.hasNext(); override fun next() = i.next(); override fun remove() = throw UnsupportedOperationException() } }
}
