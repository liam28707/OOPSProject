package com.campus.hub.engine;

import com.campus.hub.exception.GenerationFailedException;
import com.campus.hub.model.Timetable;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import javax.swing.SwingWorker;

/**
 * Runs the generator off the Event Dispatch Thread. Progress goes through publish()/process();
 * {@code cancel(true)} interrupts the worker, which the generator checks at every step.
 * The result is handed to {@code onDone} on the EDT; saving and events are the caller's job
 * so that the engine package stays below storage and event.
 */
public class GenerationTask extends SwingWorker<Timetable, Integer> {
    private final TimetableGenerator generator;
    private final List<SessionRequest> requests;
    private final IntConsumer onProgress;
    private final BiConsumer<Timetable, Exception> onDone;
    private volatile int lastProgress;

    public GenerationTask(TimetableGenerator generator, List<SessionRequest> requests,
                          IntConsumer onProgress, BiConsumer<Timetable, Exception> onDone) {
        this.generator = generator;
        this.requests = requests;
        this.onProgress = onProgress;
        this.onDone = onDone;
    }

    @Override
    protected Timetable doInBackground() throws GenerationFailedException {
        generator.setProgressListener(p -> {
            lastProgress = p;
            publish(p);
        });
        return generator.generate(requests);
    }

    @Override
    protected void process(List<Integer> chunks) {
        onProgress.accept(chunks.get(chunks.size() - 1));
    }

    @Override
    protected void done() {
        try {
            onDone.accept(get(), null);
        } catch (CancellationException e) {
            generator.cancel();
            onDone.accept(null, new GenerationFailedException("Generation cancelled; the old timetable is kept", "-"));
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            onDone.accept(null, cause instanceof Exception ? (Exception) cause : e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            onDone.accept(null, e);
        }
    }

    public int progressOf() {
        return lastProgress;
    }
}
