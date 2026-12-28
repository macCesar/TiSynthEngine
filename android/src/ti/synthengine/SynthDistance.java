package ti.synthengine;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;

/** Control-thread binding. The audio callback only receives the resulting scalar. */
final class SynthDistance {
    private static final class Point {
        private final Object proxy;
        private final Method getX, getY;
        private final double x, y;

        Point(Object value) throws ReflectiveOperationException {
            if (value instanceof Map) {
                Map<?, ?> point = (Map<?, ?>)value;
                proxy = null;
                getX = getY = null;
                x = number(point.get("x"));
                y = number(point.get("y"));
            } else {
                if (value == null) throw new IllegalArgumentException();
                proxy = value;
                getX = getter(value, "getX");
                getY = getter(value, "getY");
                x = y = 0;
            }
        }

        private static Method getter(Object proxy, String name) throws NoSuchMethodException {
            Method method = proxy.getClass().getMethod(name);
            Class<?> type = method.getReturnType();
            if (Modifier.isStatic(method.getModifiers()) ||
                    !(type == float.class || type == double.class || type == int.class ||
                      type == long.class || Number.class.isAssignableFrom(type))) {
                throw new IllegalArgumentException();
            }
            return method;
        }

        double x() throws ReflectiveOperationException { return proxy == null ? x : number(getX.invoke(proxy)); }
        double y() throws ReflectiveOperationException { return proxy == null ? y : number(getY.invoke(proxy)); }
    }

    private static double number(Object value) {
        if (!(value instanceof Number)) throw new IllegalArgumentException();
        double v = ((Number)value).doubleValue();
        if (!Double.isFinite(v)) throw new IllegalArgumentException();
        return v;
    }

    private final Point source, listener;
    private final double near, far;
    private final boolean quadratic;
    final int[] ids;
    double sent = -1;
    int count;

    SynthDistance(int[] ids, Map<?, ?> request) throws ReflectiveOperationException {
        this.ids = ids;
        count = ids.length;
        if (Boolean.TRUE.equals(request.get("remove"))) {
            source = listener = null;
            near = far = 0;
            quadratic = false;
            return;
        }
        near = number(request.get("minDistance"));
        far = number(request.get("maxDistance"));
        quadratic = "quadratic".equals(request.get("curve"));
        if (near < 0 || far <= near || (!quadratic && !"linear".equals(request.get("curve"))))
            throw new IllegalArgumentException();
        source = new Point(request.get("source"));
        listener = new Point(request.get("listener"));
    }

    boolean follows() { return source != null && (source.proxy != null || listener.proxy != null); }

    double gain() {
        if (source == null) return 1;
        try {
            double distance = Math.hypot(source.x() - listener.x(), source.y() - listener.y());
            if (distance <= near) return 1;
            if (distance >= far) return 0;
            double fraction = (far - distance) / (far - near);
            return quadratic ? fraction * fraction : fraction;
        } catch (ReflectiveOperationException | RuntimeException invalidPosition) {
            return Double.NaN;
        }
    }

    void remove(int id) {
        for (int i = 0; i < count; i++) {
            if (ids[i] == id) { ids[i] = ids[--count]; return; }
        }
    }
}
