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

internal inline fun <T, R, C : MutableCollection<in R>> Iterable<T>.fastMapTo(destination: C, transform: (T) -> R): C {
    fastForEach {
        destination.add(transform(it))
    }
    return destination
}

internal inline fun <T, R, C : MutableCollection<in R>> Iterable<T>.fastFlatMapTo(destination: C, transform: (T) -> Collection<R>): C {
    fastForEach {
        destination.addAll(transform(it))
    }
    return destination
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

internal inline fun <T, R : Any> Iterable<T>.fastMapNotNullToSet(transform: (T) -> R?): Set<R> {
    var result: LinkedHashSet<R>? = null
    fastForEach {
        val value = transform(it)
        if (value != null) {
            (result ?: LinkedHashSet<R>().also { set -> result = set }).add(value)
        }
    }
    return result ?: emptySet()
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
