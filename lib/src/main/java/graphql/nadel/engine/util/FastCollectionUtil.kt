package graphql.nadel.engine.util

internal inline fun <T> Iterable<T>.fastForEach(action: (T) -> Unit) {
    if (this is List<T> && this is RandomAccess) {
        for (index in indices) {
            action(this[index])
        }
    } else {
        // Index access on a List without RandomAccess, e.g. LinkedList, is O(n) so those keep using the Iterator
        for (element in this) {
            action(element)
        }
    }
}

internal inline fun <T> Iterable<T>.fastAny(predicate: (T) -> Boolean): Boolean {
    fastForEach {
        if (predicate(it)) {
            return true
        }
    }
    return false
}

internal inline fun <T> Iterable<T>.fastAll(predicate: (T) -> Boolean): Boolean {
    fastForEach {
        if (!predicate(it)) {
            return false
        }
    }
    return true
}

internal inline fun <T> Iterable<T>.fastFirstOrNull(predicate: (T) -> Boolean): T? {
    fastForEach {
        if (predicate(it)) {
            return it
        }
    }
    return null
}

internal inline fun <T, R> Iterable<T>.fastFold(initial: R, operation: (acc: R, T) -> R): R {
    var accumulator = initial
    fastForEach {
        accumulator = operation(accumulator, it)
    }
    return accumulator
}

internal inline fun <T, R> Collection<T>.fastMap(transform: (T) -> R): List<R> {
    if (isEmpty()) {
        return emptyList()
    }
    val result = ArrayList<R>(size)
    fastForEach {
        result.add(transform(it))
    }
    return result
}

internal inline fun <T, R> Iterable<T>.fastMapTo(factory: () -> MutableSet<R>, transform: (T) -> R): Set<R> {
    var result: MutableSet<R>? = null
    fastForEach {
        (result ?: factory().also { set -> result = set }).add(transform(it))
    }
    return result ?: emptySet()
}

@JvmName("fastMapToList")
internal inline fun <T, R> Iterable<T>.fastMapTo(factory: () -> MutableList<R>, transform: (T) -> R): List<R> {
    var result: MutableList<R>? = null
    fastForEach {
        (result ?: factory().also { list -> result = list }).add(transform(it))
    }
    return result ?: emptyList()
}

internal inline fun <T, R> Iterable<T>.fastFlatMapTo(factory: () -> MutableSet<R>, transform: (T) -> Collection<R>): Set<R> {
    var result: MutableSet<R>? = null
    fastForEach {
        val values = transform(it)
        if (values.isNotEmpty()) {
            (result ?: factory().also { set -> result = set }).addAll(values)
        }
    }
    return result ?: emptySet()
}

@JvmName("fastFlatMapToList")
internal inline fun <T, R> Iterable<T>.fastFlatMapTo(factory: () -> MutableList<R>, transform: (T) -> Collection<R>): List<R> {
    var result: MutableList<R>? = null
    fastForEach {
        val values = transform(it)
        if (values.isNotEmpty()) {
            (result ?: factory().also { list -> result = list }).addAll(values)
        }
    }
    return result ?: emptyList()
}

internal inline fun <T, R : Any> Iterable<T>.fastMapNotNull(transform: (T) -> R?): List<R> {
    var result: ArrayList<R>? = null
    fastForEach {
        val value = transform(it)
        if (value != null) {
            (result ?: ArrayList<R>().also { list -> result = list }).add(value)
        }
    }
    return result ?: emptyList()
}

internal inline fun <T, R : Any> Iterable<T>.fastMapNotNullTo(factory: () -> MutableSet<R>, transform: (T) -> R?): Set<R> {
    var result: MutableSet<R>? = null
    fastForEach {
        val value = transform(it)
        if (value != null) {
            (result ?: factory().also { set -> result = set }).add(value)
        }
    }
    return result ?: emptySet()
}

@JvmName("fastMapNotNullToList")
internal inline fun <T, R : Any> Iterable<T>.fastMapNotNullTo(factory: () -> MutableList<R>, transform: (T) -> R?): List<R> {
    var result: MutableList<R>? = null
    fastForEach {
        val value = transform(it)
        if (value != null) {
            (result ?: factory().also { list -> result = list }).add(value)
        }
    }
    return result ?: emptyList()
}

internal inline fun <T> Iterable<T>.fastFilter(predicate: (T) -> Boolean): List<T> {
    var result: ArrayList<T>? = null
    fastForEach {
        if (predicate(it)) {
            (result ?: ArrayList<T>().also { list -> result = list }).add(it)
        }
    }
    return result ?: emptyList()
}

internal inline fun <K, V, R> Map<K, V>.fastMapValues(transform: (Map.Entry<K, V>) -> R): Map<K, R> {
    if (isEmpty()) {
        return emptyMap()
    }
    return mapValues(transform)
}

internal inline fun <T, K, C : MutableCollection<in T>> Iterable<T>.fastGroupByTo(
    groupFactory: () -> C,
    keySelector: (T) -> K,
): Map<K, C> {
    val groups = LinkedHashMap<K, C>()
    fastForEach {
        groups.getOrPut(keySelector(it), groupFactory).add(it)
    }
    return groups
}

internal inline fun <T, K> Iterable<T>.fastGroupBy(keySelector: (T) -> K): Map<K, List<T>> {
    return fastGroupByTo(::ArrayList, keySelector)
}

internal fun <T> Collection<Collection<T>>.fastFlatten(): List<T> {
    if (isEmpty()) {
        return emptyList()
    }
    var size = 0
    for (collection in this) {
        size += collection.size
    }
    val result = ArrayList<T>(size)
    for (collection in this) {
        result.addAll(collection)
    }
    return result
}

internal inline fun <K, V, R : Any> Map<K, V>.fastMapValuesNotNull(transform: (Map.Entry<K, V>) -> R?): Map<K, R> {
    if (isEmpty()) {
        return emptyMap()
    }
    var result: LinkedHashMap<K, R>? = null
    for (entry in this) {
        val value = transform(entry) ?: continue
        (result ?: LinkedHashMap<K, R>().also { map -> result = map })[entry.key] = value
    }
    return result ?: emptyMap()
}
