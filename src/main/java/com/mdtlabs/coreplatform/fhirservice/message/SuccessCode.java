package com.mdtlabs.coreplatform.fhirservice.message;

/**
 * <p>
 * Success code to fetch message from property. Property
 * file(application.property) present in resource folder.
 * </p>
 *
 * @author Nandhakumar created on Feb 05, 2024
 */
public enum SuccessCode {

	HEALTH_CHEACK(9000);
	
	private int key;

	SuccessCode(int key) {
		this.key = key;
	}

	public int getKey() {
		return this.key;
	}
}
