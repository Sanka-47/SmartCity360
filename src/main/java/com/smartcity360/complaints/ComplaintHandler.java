package com.smartcity360.complaints;

/**
 * Chain of Responsibility: Abstract Handler
 * Defines the contract for processing citizen complaints and maintains
 * the link to the next authority tier in the chain.
 */
public abstract class ComplaintHandler {

    protected ComplaintHandler nextHandler;

    public void setNextHandler(ComplaintHandler handler) {
        this.nextHandler = handler;
    }

    public ComplaintHandler getNextHandler() {
        return nextHandler;
    }

    /**
     * Processes the incoming complaint or delegates it to nextHandler.
     *
     * @param complaint The complaint request to process
     */
    public abstract void handleComplaint(Complaint complaint);
}
