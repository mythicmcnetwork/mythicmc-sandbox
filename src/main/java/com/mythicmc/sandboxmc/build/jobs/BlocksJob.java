package com.mythicmc.sandboxmc.build.jobs;

import com.mythicmc.sandboxmc.build.tools.CreativeToolType;

import java.util.concurrent.CompletableFuture;

public class BlocksJob {
    private final String name;
    private final JobOwner owner;
    private final CreativeToolType toolType;
    private final int ticketNumber;
    private final BlocksWork work;
    private final CompletableFuture<JobCompletion> future = new CompletableFuture<>();

    private boolean ended;
    private boolean cancelled;
    private Throwable failure;
    private int lastBlocksPerTick = 1;
    private final long jobStartNanos = System.nanoTime();
    private long cpuNanos;

    public BlocksJob(String name, JobOwner owner, CreativeToolType toolType, int ticketNumber, BlocksWork work) {
        this.name = name;
        this.owner = owner;
        this.toolType = toolType;
        this.ticketNumber = ticketNumber;
        this.work = work;
    }

    public String getName() {
        return name;
    }

    public JobOwner getOwner() {
        return owner;
    }

    public CreativeToolType getToolType() {
        return toolType;
    }

    public int getTicketNumber() {
        return ticketNumber;
    }

    public BlocksWork getWork() {
        return work;
    }

    public boolean isEnded() {
        return ended;
    }

    public boolean wasCancelled() {
        return cancelled;
    }

    public int getETATicks() {
        int todo = work.getTotalToPlace() - work.getPlacedSoFar();
        if (todo <= 0) return 0;
        return (int) Math.ceil((double) todo / lastBlocksPerTick);
    }

    public double getETASeconds() {
        return getETATicks() * 0.05;
    }

    public CompletableFuture<JobCompletion> future() {
        return future;
    }

    public void setLastBlocksPerTick(int blocksPerTick) {
        this.lastBlocksPerTick = blocksPerTick;
    }

    // Marks the job ended but does NOT complete the future: the queue settles it once the job has left
    // the job list, see settle().
    public void run(int blocksToPlace) {
        if (ended || blocksToPlace <= 0) return;
        lastBlocksPerTick = blocksToPlace;

        long pieceStartNanos = System.nanoTime();
        int goal = work.getPlacedSoFar() + blocksToPlace;
        try {
            ended = work.work(() -> work.getPlacedSoFar() < goal);
        } catch (Throwable t) {
            failure = t;
            ended = true;
            return;
        }

        cpuNanos += System.nanoTime() - pieceStartNanos;
    }

    public void cancel() {
        cancelled = true;
        ended = true;
        settle();
    }

    // Completes the future and runs its continuations. The queue calls this only after removing the job, since
    // continuations often submit follow-up work over the same blocks and would collide with an ended job.
    void settle() {
        if (future.isDone()) {
            return;
        }
        if (failure != null) {
            future.completeExceptionally(failure);
            return;
        }

        long wallNanos = System.nanoTime() - jobStartNanos;
        future.complete(new JobCompletion(cancelled, wallNanos, cpuNanos, work.hadOutOfBounds(), work.getChange()));
    }
}
