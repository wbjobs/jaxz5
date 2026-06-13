package org.springframework.data.rest.core.event;

import java.io.Serial;

/**
 * Event emitted after a resource has been read.
 *
 * @author Greg Turnquist
 */
public class AfterReadEvent extends RepositoryEvent {

	private static final @Serial long serialVersionUID = 3917856247195683214L;

	public AfterReadEvent(Object source) {
		super(source);
	}
}
