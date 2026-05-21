package com.example.project.soap;

import jakarta.xml.soap.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SoapClientTest {

    private SoapClient soapClient;

    @BeforeEach
    void setUp() {
        soapClient = new SoapClient();
    }

    @Test
    void callSoap_returnsValidSoapResponse_whenConnectionSucceeds() throws Exception {
        SOAPConnectionFactory mockFactory = mock(SOAPConnectionFactory.class);
        SOAPConnection mockConnection = mock(SOAPConnection.class);
        SOAPMessage mockResponse = mock(SOAPMessage.class);

        try (MockedStatic<SOAPConnectionFactory> factoryStatic = Mockito.mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance).thenReturn(mockFactory);
            when(mockFactory.createConnection()).thenReturn(mockConnection);
            when(mockConnection.call(any(SOAPMessage.class), eq("http://192.168.0.100:90/iclock/WebAPIService.asmx")))
                    .thenReturn(mockResponse);
            doNothing().when(mockResponse).writeTo(any());

            SOAPMessage result = soapClient.callSoap("2024-01-01", "2024-01-31");

            assertNotNull(result);
            assertSame(mockResponse, result);
            verify(mockConnection, times(1)).call(any(SOAPMessage.class), eq("http://192.168.0.100:90/iclock/WebAPIService.asmx"));
        }
    }

    @Test
    void callSoap_throwsException_whenConnectionFails() throws Exception {
        SOAPConnectionFactory mockFactory = mock(SOAPConnectionFactory.class);
        SOAPConnection mockConnection = mock(SOAPConnection.class);

        try (MockedStatic<SOAPConnectionFactory> factoryStatic = Mockito.mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance).thenReturn(mockFactory);
            when(mockFactory.createConnection()).thenReturn(mockConnection);
            when(mockConnection.call(any(SOAPMessage.class), any()))
                    .thenThrow(new SOAPException("Connection refused"));

            Exception exception = assertThrows(Exception.class, () -> soapClient.callSoap("2024-01-01", "2024-01-31"));
            assertEquals("Connection refused", exception.getMessage());
        }
    }

    @Test
    void callSoap_throwsException_whenFactoryCreationFails() throws Exception {
        try (MockedStatic<SOAPConnectionFactory> factoryStatic = Mockito.mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance)
                    .thenThrow(new SOAPException("Factory unavailable"));

            Exception exception = assertThrows(Exception.class, () -> soapClient.callSoap("2024-01-01", "2024-01-31"));
            assertEquals("Factory unavailable", exception.getMessage());
        }
    }

    @Test
    void callSoap_sendsRequestWithCorrectUrl() throws Exception {
        SOAPConnectionFactory mockFactory = mock(SOAPConnectionFactory.class);
        SOAPConnection mockConnection = mock(SOAPConnection.class);
        SOAPMessage mockResponse = mock(SOAPMessage.class);

        try (MockedStatic<SOAPConnectionFactory> factoryStatic = Mockito.mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance).thenReturn(mockFactory);
            when(mockFactory.createConnection()).thenReturn(mockConnection);
            when(mockConnection.call(any(SOAPMessage.class), eq("http://192.168.0.100:90/iclock/WebAPIService.asmx")))
                    .thenReturn(mockResponse);
            doNothing().when(mockResponse).writeTo(any());

            soapClient.callSoap("2024-06-01", "2024-06-30");

            verify(mockConnection).call(
                    any(SOAPMessage.class),
                    eq("http://192.168.0.100:90/iclock/WebAPIService.asmx")
            );
        }
    }

    @Test
    void callSoap_printsResponseToSystemOut() throws Exception {
        SOAPConnectionFactory mockFactory = mock(SOAPConnectionFactory.class);
        SOAPConnection mockConnection = mock(SOAPConnection.class);
        SOAPMessage mockResponse = mock(SOAPMessage.class);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(baos));

        try (MockedStatic<SOAPConnectionFactory> factoryStatic = Mockito.mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance).thenReturn(mockFactory);
            when(mockFactory.createConnection()).thenReturn(mockConnection);
            when(mockConnection.call(any(SOAPMessage.class), any())).thenReturn(mockResponse);
            doNothing().when(mockResponse).writeTo(any());

            soapClient.callSoap("2024-01-01", "2024-01-31");

            String output = baos.toString();
            assertTrue(output.contains("