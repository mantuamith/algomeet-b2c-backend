package com.algomeet.notificationservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
public class SessionMetadata implements Serializable{
	private static final long serialVersionUID = 1L;
	public SessionMetadata() {		
	}
	
	private String sessionId;
	private boolean isActive;
}
