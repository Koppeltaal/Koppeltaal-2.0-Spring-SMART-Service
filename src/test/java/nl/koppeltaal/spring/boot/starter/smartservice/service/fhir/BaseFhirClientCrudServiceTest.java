package nl.koppeltaal.spring.boot.starter.smartservice.service.fhir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IClientExecutable;
import ca.uhn.fhir.rest.gclient.IGetPageTyped;
import ca.uhn.fhir.rest.gclient.IQuery;
import java.util.List;
import nl.koppeltaal.spring.boot.starter.smartservice.configuration.SmartServiceConfiguration;
import nl.koppeltaal.spring.boot.starter.smartservice.dto.DeviceDtoConverter;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Device;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@SuppressWarnings({"rawtypes", "unchecked"})
class BaseFhirClientCrudServiceTest {

	private static final FhirContext FHIR_CONTEXT = FhirContext.forR4();

	@Mock private SmartServiceConfiguration smartServiceConfiguration;
	@Mock private SmartClientCredentialService smartClientCredentialService;
	@Mock private DeviceDtoConverter deviceDtoConverter;
	@Mock private AuditEventFhirClientService auditEventFhirClientService;

	private IGenericClient client;
	private DeviceFhirClientService service;

	@BeforeEach
	void setUp() {
		when(smartServiceConfiguration.getSearchPageSize()).thenReturn(200);
		when(smartServiceConfiguration.getMaxSearchPages()).thenReturn(10);
		client = mock(IGenericClient.class, RETURNS_DEEP_STUBS);
		BaseFhirClientService.iGenericClient = client;
		service = new DeviceFhirClientService(smartServiceConfiguration, smartClientCredentialService,
				FHIR_CONTEXT, deviceDtoConverter, auditEventFhirClientService);
	}

	@AfterEach
	void tearDown() {
		BaseFhirClientService.iGenericClient = null;
	}

	private static void returnsSelfOnHeaders(IClientExecutable executable) {
		when(executable.withAdditionalHeader(anyString(), any())).thenReturn(executable);
	}

	private Bundle bundleWithDevices(int count, boolean hasNext) {
		Bundle bundle = new Bundle();
		for (int i = 0; i < count; i++) {
			Device device = new Device();
			device.setId("device-" + System.identityHashCode(device));
			bundle.addEntry().setResource(device);
		}
		if (hasNext) {
			bundle.addLink().setRelation(Bundle.LINK_NEXT).setUrl("http://example.org/fhir?page=next");
		}
		return bundle;
	}

	@Test
	void getResourcesFollowsAllSearchResultPages() {
		Bundle page1 = bundleWithDevices(2, true);
		Bundle page2 = bundleWithDevices(2, true);
		Bundle page3 = bundleWithDevices(1, false);

		IQuery query = client.search().forResource("Device").returnBundle(Bundle.class);
		returnsSelfOnHeaders(query);
		when(query.execute()).thenReturn(page1);

		IGetPageTyped nextFromPage1 = mock(IGetPageTyped.class);
		returnsSelfOnHeaders(nextFromPage1);
		when(nextFromPage1.execute()).thenReturn(page2);
		when(client.loadPage().next(page1)).thenReturn(nextFromPage1);

		IGetPageTyped nextFromPage2 = mock(IGetPageTyped.class);
		returnsSelfOnHeaders(nextFromPage2);
		when(nextFromPage2.execute()).thenReturn(page3);
		when(client.loadPage().next(page2)).thenReturn(nextFromPage2);

		List<Device> devices = service.getResources();

		assertThat(devices).hasSize(5);
	}

	@Test
	void getResourcesStopsAtConfiguredMaxPages() {
		when(smartServiceConfiguration.getMaxSearchPages()).thenReturn(2);
		Bundle page1 = bundleWithDevices(2, true);
		Bundle page2 = bundleWithDevices(2, true);
		Bundle page3 = bundleWithDevices(1, false);

		IQuery query = client.search().forResource("Device").returnBundle(Bundle.class);
		returnsSelfOnHeaders(query);
		when(query.execute()).thenReturn(page1);

		IGetPageTyped nextFromPage1 = mock(IGetPageTyped.class);
		returnsSelfOnHeaders(nextFromPage1);
		when(nextFromPage1.execute()).thenReturn(page2);
		when(client.loadPage().next(page1)).thenReturn(nextFromPage1);

		IGetPageTyped nextFromPage2 = mock(IGetPageTyped.class);
		returnsSelfOnHeaders(nextFromPage2);
		when(nextFromPage2.execute()).thenReturn(page3);
		when(client.loadPage().next(page2)).thenReturn(nextFromPage2);

		List<Device> devices = service.getResources();

		assertThat(devices).hasSize(4);
	}

	@Test
	void getResourcesWithSinglePageDoesNotLoadFurtherPages() {
		Bundle onlyPage = bundleWithDevices(3, false);

		IQuery query = client.search().forResource("Device").returnBundle(Bundle.class);
		returnsSelfOnHeaders(query);
		when(query.execute()).thenReturn(onlyPage);

		List<Device> devices = service.getResources();

		assertThat(devices).hasSize(3);
		verify(client, never()).loadPage();
	}
}
