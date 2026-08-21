/*
 * Copyright (c) Stichting Koppeltaal 2021.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package nl.koppeltaal.spring.boot.starter.smartservice.configuration;

import ca.uhn.fhir.context.FhirContext;
import jakarta.annotation.PostConstruct;
import nl.koppeltaal.springbootstarterjwks.config.JwksConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

@Configuration
@ConfigurationProperties(prefix = "fhir.smart.service")
@ConditionalOnClass(JwksConfiguration.class)
public class SmartServiceConfiguration {
	String fhirServerUrl;
	String clientId;
	String deviceRef;
	String scope = "*/read";
	String metaSourceUuid;
	boolean auditEventsEnabled = true;
	boolean bearerTokenEnabled = true;
	int socketTimeout = 20000;
	int connectTimeout = 20000;
	/** Page size requested via _count on searches; HAPI servers cap this at their max_page_size (default 200). */
	int searchPageSize = 200;
	/** Maximum number of result pages a single search will follow before giving up with a warning. */
	int maxSearchPages = 10;

	@Bean
	public FhirContext fhirContext() {
		FhirContext fhirContext = FhirContext.forR4();
		fhirContext.getRestfulClientFactory().setSocketTimeout(socketTimeout);
		fhirContext.getRestfulClientFactory().setConnectTimeout(connectTimeout);
		return fhirContext;
	}

	@PostConstruct
	public void validate() {
		Assert.notNull(fhirServerUrl, "The config property [fhir.smart.service.fhirServerUrl] is required to communicate  with the FHIR Store");
		Assert.notNull(clientId, "The config property [fhir.smart.service.clientId] is required to communicate with the FHIR Store");
		Assert.notNull(deviceRef, "The config property [fhir.smart.service.deviceRef] is required to create AuditEvents");
		Assert.notNull(metaSourceUuid, "The config property [fhir.smart.service.metaSourceUuid] is required to set a source on entities");
		Assert.isTrue(deviceRef.startsWith("Device/"), "The config property [fhir.smart.service.deviceRef] must start with \"Device/\"");
	}

	public int getSearchPageSize() {
		return searchPageSize;
	}

	public void setSearchPageSize(int searchPageSize) {
		this.searchPageSize = searchPageSize;
	}

	public int getMaxSearchPages() {
		return maxSearchPages;
	}

	public void setMaxSearchPages(int maxSearchPages) {
		this.maxSearchPages = maxSearchPages;
	}

	public String getFhirServerUrl() {
		return fhirServerUrl;
	}

	public void setFhirServerUrl(String fhirServerUrl) {
		this.fhirServerUrl = fhirServerUrl;
	}

	public String getClientId() {
		return clientId;
	}

	public void setClientId(String clientId) {
		this.clientId = clientId;
	}

	public String getDeviceRef() {
		return deviceRef;
	}

	public void setDeviceRef(String deviceRef) {
		this.deviceRef = deviceRef;
	}

	public String getScope() {
		return scope;
	}

	public void setScope(String scope) {
		this.scope = scope;
	}

	public String getMetaSourceUuid() {
		return metaSourceUuid;
	}

	public void setMetaSourceUuid(String metaSourceUuid) {
		this.metaSourceUuid = metaSourceUuid;
	}

	public boolean isAuditEventsEnabled() {
		return auditEventsEnabled;
	}

	public void setAuditEventsEnabled(boolean auditEventsEnabled) {
		this.auditEventsEnabled = auditEventsEnabled;
	}

	public boolean isBearerTokenEnabled() {
		return bearerTokenEnabled;
	}

	public void setBearerTokenEnabled(boolean bearerTokenEnabled) {
		this.bearerTokenEnabled = bearerTokenEnabled;
	}

	public int getSocketTimeout() {
		return socketTimeout;
	}

	public void setSocketTimeout(int socketTimeout) {
		this.socketTimeout = socketTimeout;
	}

	public int getConnectTimeout() {
		return connectTimeout;
	}

	public void setConnectTimeout(int connectTimeout) {
		this.connectTimeout = connectTimeout;
	}

	@Override
	public String toString() {
		return "SmartServiceConfiguration{" +
				"fhirServerUrl='" + fhirServerUrl + '\'' +
				", clientId='" + clientId + '\'' +
				", deviceRef='" + deviceRef + '\'' +
				", scope='" + scope + '\'' +
				", metaSourceUuid='" + metaSourceUuid + '\'' +
				", auditEventsEnabled=" + auditEventsEnabled +
				", bearerTokenEnabled=" + bearerTokenEnabled +
				", socketTimeout=" + socketTimeout +
				", connectTimeout=" + connectTimeout +
				'}';
	}

}
