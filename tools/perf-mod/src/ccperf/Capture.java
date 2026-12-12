package ccperf;

import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL33C.*;
import static ccperf.Diagnostics.*;

final class Capture {
    final Request job;
    private final Minecraft mc = Minecraft.getInstance();
    private final java.lang.management.ThreadMXBean threads = ManagementFactory.getThreadMXBean();
    private final List<java.lang.management.GarbageCollectorMXBean> collectors = ManagementFactory.getGarbageCollectorMXBeans();
    private final long gcStart = gcTime(), pauses = gcCount(), allocStart = allocated();
    private final long start = System.nanoTime();
    private long last, lastCpu, totalCpu, totalGpu, bucketGpu, bucketCpu, bucketGc = gcStart;
    private int bucketFrames, bucketSamples, gpuSamples, background;
    private long bucketStart = start, worst;
    private final ArrayList<Point> points = new ArrayList<>();
    private final ArrayList<Long> durations = new ArrayList<>();
    long tickStart, tickTime;
    int ticks;
    private record Query(int from, int to) {}
    private final ArrayDeque<Query> waiting = new ArrayDeque<>();
    private Query current;
    private final boolean gpu = GL.getCapabilities().OpenGL33;
    private final ConcurrentHashMap<String,Integer> paths = new ConcurrentHashMap<>();
    private ScheduledExecutorService sampler;

    Capture(Request job) {
        this.job = job;
        if (job.profile()) {
            // Sample elapsed render-thread time, including waits. No source paths, arguments or other process data.
            Thread render = Thread.currentThread();
            sampler = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().daemon().name("ccperf-sampler").factory());
            sampler.scheduleWithFixedDelay(() -> {
                var trace = render.getStackTrace();
                StringJoiner path = new StringJoiner(" ← ");
                for (int i=0; i<Math.min(16,trace.length); i++) {
                    String method = trace[i].getClassName().split("/",2)[0]+"."+trace[i].getMethodName();
                    if (method.length()+path.length()>1700) break;
                    path.add(method);
                }
                if (path.length()>0) paths.merge(path.toString(),1,Integer::sum);
            }, 0, 13, TimeUnit.MILLISECONDS);
            sampler.schedule(sampler::shutdown,job.seconds(),TimeUnit.SECONDS);
        }
    }

    long gcTime() { return collectors.stream().mapToLong(g -> Math.max(0,g.getCollectionTime())).sum(); }
    long gcCount() { return collectors.stream().mapToLong(g -> Math.max(0,g.getCollectionCount())).sum(); }
    long allocated() {
        if (threads instanceof com.sun.management.ThreadMXBean vm && vm.isThreadAllocatedMemorySupported()
                && vm.isThreadAllocatedMemoryEnabled()) return vm.getTotalThreadAllocatedBytes();
        return -1;
    }
    int heap() { return (int)((Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory()) >> 20); }
    static double avg(long nanos,int n) { return n==0 ? -1 : Math.round(nanos / (10000.0*n)) / 100.0; }
    static double rate(long n,long nanos) { return Math.round(1e10*n/nanos)/10.0; }

    boolean frame() {
        long now = System.nanoTime();
        long cpu = threads.isCurrentThreadCpuTimeSupported() ? threads.getCurrentThreadCpuTime() : -1;
        while (!waiting.isEmpty() && glGetQueryObjecti(waiting.peek().to,GL_QUERY_RESULT_AVAILABLE)!=0) {
            var q = waiting.remove();
            long delta = glGetQueryObjecti64(q.to,GL_QUERY_RESULT)-glGetQueryObjecti64(q.from,GL_QUERY_RESULT);
            if (delta > 0) { bucketGpu+=delta; totalGpu+=delta; gpuSamples++; bucketSamples++; }
            delete(q);
        }
        if (last != 0) {
            long delta=now-last;
            durations.add(delta);
            bucketFrames++;
            worst=Math.max(worst,delta);
            if (lastCpu>=0 && cpu>=lastCpu) { totalCpu+=cpu-lastCpu; bucketCpu+=cpu-lastCpu; }
            if (!mc.isWindowActive()) background++;
        } else bucketStart=now;
        last=now; lastCpu=cpu;
        boolean ended = now-start >= job.seconds()*1_000_000_000L && !durations.isEmpty();
        if (bucketFrames>0 && (now-bucketStart>=1_000_000_000L || ended)) {
            long gc=gcTime();
            points.add(new Point((int)Math.ceil((now-start)/1e9),rate(bucketFrames,now-bucketStart),
                avg(worst,1),cpu<0?-1:avg(bucketCpu,bucketFrames),avg(bucketGpu,bucketSamples),heap(),gc-bucketGc));
            bucketFrames=0; bucketSamples=0; bucketGpu=0; bucketCpu=0; worst=0; bucketStart=now; bucketGc=gc;
        }
        if (ended) return true;
        // Timestamps can coexist with the game's own GL_TIME_ELAPSED query. Never wait for a result.
        if (gpu && waiting.size()<16 && current==null) {
            current=new Query(glGenQueries(),glGenQueries());
            glQueryCounter(current.from,GL_TIMESTAMP);
        }
        return false;
    }

    void endGpu() {
        if (current==null) return;
        glQueryCounter(current.to, GL_TIMESTAMP);
        waiting.add(current);
        current=null;
    }

    static void delete(Query q) { glDeleteQueries(q.from); glDeleteQueries(q.to); }
    void close() {
        if (sampler!=null) sampler.shutdownNow();
        if (current!=null) delete(current);
        waiting.forEach(Capture::delete);
    }

    String shader() {
        try {
            Class<?> api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            return (boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)) ? "On" : "Off";
        } catch (ReflectiveOperationException ex) { return "Unknown"; }
    }

    byte[] report() {
        int n=durations.size();
        durations.sort(Long::compare);
        int slow=(n+99)/100;
        long time=durations.stream().mapToLong(Long::longValue).sum();
        long tail=durations.subList(n-slow,n).stream().mapToLong(Long::longValue).sum();
        var top = new ArrayList<>(paths.entrySet().stream().sorted(Map.Entry.<String,Integer>comparingByValue().reversed())
            .limit(30).map(e -> new Diagnostics.Stack(e.getValue(),e.getKey())).toList());
        long bytes=allocated();
        var m=new Metrics(n,rate(n,time),rate(slow,tail),avg(durations.get((int)Math.ceil(.95*n)-1),1),
            avg(durations.get((int)Math.ceil(.99*n)-1),1),lastCpu<0?-1:avg(totalCpu,n),avg(totalGpu,gpuSamples),
            gpuSamples,avg(tickTime,ticks),heap(),(int)(Runtime.getRuntime().maxMemory()>>20),
            allocStart<0 || bytes<allocStart ? -1 : rate((bytes-allocStart)/1024,last-start)/1024,
            gcTime()-gcStart,gcCount()-pauses,mc.getWindow().getWidth(),mc.getWindow().getHeight(),
            mc.options.getEffectiveRenderDistance(),mc.options.framerateLimit().get(),mc.options.enableVsync().get(),
            shader(),background,points,paths.values().stream().mapToInt(Integer::intValue).sum(),top);
        byte[] result = JSON.toJson(m).getBytes(StandardCharsets.UTF_8);
        while (result.length>MAX_BYTES && !top.isEmpty()) {
            top.removeLast();
            result=JSON.toJson(m).getBytes(StandardCharsets.UTF_8);
        }
        return result.length>MAX_BYTES ? new byte[0] : result;
    }
}
