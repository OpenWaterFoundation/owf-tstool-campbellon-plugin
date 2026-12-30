// CampbellONDataStore - class that implements the CampbellONDataStore plugin datastore

/* NoticeStart

OWF TSTool CampbellON Plugin
Copyright (C) 2025-2027 Open Water Foundation

OWF TSTool CampbellON Plugin is free software:  you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

OWF TSTool CampbellON Plugin is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

You should have received a copy of the GNU General Public License
    along with OWF TSTool CampbellON Plugin.  If not, see <https://www.gnu.org/licenses/>.

NoticeEnd */

package org.openwaterfoundation.tstool.plugin.campbellon.datastore;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.openwaterfoundation.tstool.plugin.campbellon.PluginMeta;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.Asset;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.AssetMetadata;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.Datastream;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.DatastreamDatapoint;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.DatastreamDatapointData;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.DatastreamMetadata;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.Location;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.MeasurementClassificationType;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.Organization;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.Station;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.StationComparator;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.StationMetadata;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.TimeSeriesCatalog;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.Token;
import org.openwaterfoundation.tstool.plugin.campbellon.dto.Variable;
import org.openwaterfoundation.tstool.plugin.campbellon.ui.CampbellON_TimeSeries_CellRenderer;
import org.openwaterfoundation.tstool.plugin.campbellon.ui.CampbellON_TimeSeries_InputFilter_JPanel;
import org.openwaterfoundation.tstool.plugin.campbellon.ui.CampbellON_TimeSeries_TableModel;
import org.openwaterfoundation.tstool.plugin.campbellon.util.TimeUtil;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import RTi.TS.TS;
import RTi.TS.TSIdent;
import RTi.TS.TSProgressListener;
import RTi.TS.TSUtil;
import RTi.Util.GUI.InputFilter_JPanel;
import RTi.Util.GUI.JWorksheet_AbstractExcelCellRenderer;
import RTi.Util.GUI.JWorksheet_AbstractRowTableModel;
import RTi.Util.IO.PropList;
import RTi.Util.IO.RequirementCheck;
import RTi.Util.IO.UrlReader;
import RTi.Util.IO.UrlResponse;
import RTi.Util.Message.Message;
import RTi.Util.String.MultiKeyStringDictionary;
import RTi.Util.String.StringUtil;
import RTi.Util.Time.DateTime;
import RTi.Util.Time.TimeInterval;
import riverside.datastore.AbstractWebServiceDataStore;
import riverside.datastore.DataStoreRequirementChecker;
import riverside.datastore.PluginDataStore;

public class CampbellONDataStore extends AbstractWebServiceDataStore implements DataStoreRequirementChecker, PluginDataStore {

	/**
	 * Standard request parameters:
	 * - currently nothing
	 */
	//private final String COMMON_REQUEST_PARAMETERS = "?something=something"
	//private final String COMMON_REQUEST_PARAMETERS = "";

	/**
	 * The data source to use for time series.
	 */
	private final String TS_DATA_SOURCE = "CampbellON";

	/**
	 * URL for getting the API token:
	 * - see the createAuthenticationToken() method
	 */
	//private static String TOKENS_URL = "https://iot.campbell-cloud.com/api/v1/tokens";

	/**
	 * The organization ID from the configuration file, used for authentication.
	 */
	private String organizationId = "UNKNOWN";

	/**
	 * Properties for the plugin, used to help with application integration.
	 */
	private Map<String,Object> pluginProperties = new LinkedHashMap<>();

	/**
	 * Asset list.
	 */
	List<Asset> assetList = new ArrayList<>();

	/**
	 * Datastream list.
	 */
	List<Datastream> datastreamList = new ArrayList<>();

	/**
	 * Measurement classification type list.
	 */
	List<MeasurementClassificationType> measurementClassificationTypeList = new ArrayList<>();

	/**
	 * Global organization list.
	 */
	List<Organization> organizationList = new ArrayList<>();

	/**
	 * Global station list.
	 */
	List<Station> stationList = new ArrayList<>();

	/**
	 * Global time series catalog, used to streamline creating lists for UI choices.
	 */
	private List<TimeSeriesCatalog> tscatalogList = new ArrayList<>();

	/**
	 * Global variable list.
	 */
	List<Variable> variableList = new ArrayList<>();

	/**
	 * Authentication token.
	 */
	private Token token = null;

	/**
	 * Global debug option for datastore, used for development and troubleshooting.
	 */
	private boolean debug = false;
	
	/**
	 * Maximum limit on returned data for all but data point requests:
	 * - Campbell Cloud had no maximum but CampbellOn has a limit of 1000
	 * - set for queries to handled paging
	 * - default is 100 and 1000 is the maximum
	 * - set to a low number to test paging
	 */
	private int requestLimit = 1000;

	/**
	 * Maximum limit on returned data for all but data point requests:
	 * - Campbell Cloud had no maximum but CampbellOn has a limit of 15000
	 * - set for queries to handled paging
	 * - default is 15000 and 150000 is the maximum
	 * - set to a low number to test paging
	 */
	private int requestLimitForDatastreamDatapoint = 15000;

	/**
	Constructor for web service.
	@param name identifier for the data store (will be used in commands)
	@param description name for the data store
	@param serviceRootUrl the service root URL to which specific requests will be appended, must have a trailing slash
	@param props properties to configure the datastore:
	<ul>
	<li> `Description` - description, longer than name</li>
	<li> `Enabled` - standard datastore property, indicated whether it is enabled</li>
	<li> `Name` - name of the datastore, same as name</li>
	<li> `OrganizationId` - the CampbellON organization ID</li>
	<li> `Password` - CampbellON account password</li>
	<li> `ServiceApiDocumentationUrl` - URL for the API documentation landing page</li>
	<li> `ServiceRootUrl` - the URL for the web service API, for example "ServiceRootUrl = "https://iot.campbellon.com/api/v1/"
       (previously "https://iot.campbell-cloud.com/api/v1/")</li>
	<li> `Type` - must be `CampbellONDataStore`</li>
	<li> `UserName` - CampbellON account user name</li>
	</ul>
	*/
	public CampbellONDataStore ( String name, String description, URI serviceRootUrl, PropList props ) {
		String routine = getClass().getSimpleName() + ".CampbellONDataStore";

		String prop = props.getValue("Debug");
		if ( (prop != null) && prop.equalsIgnoreCase("true") ) {
			Message.printStatus(2, routine, "Datastore \"" + name + "\" - detected Debug=true");
			this.debug = true;
		}
	    setName ( name );
	    setDescription ( description );
	    setServiceRootURI ( serviceRootUrl );
	    setProperties ( props );
		prop = props.getValue("OrganizationId");
		if ( (prop != null) && !prop.isEmpty() ) {
			this.organizationId = prop;
		}

	    // Set standard plugin properties:
        // - plugin properties can be listed in the main TSTool interface
        // - version is used to create a versioned installer and documentation.
        this.pluginProperties.put("Name", "Open Water Foundation CampbellON web services plugin");
        this.pluginProperties.put("Description", "Plugin to integrate TSTool with CampbellON web services.");
        this.pluginProperties.put("Author", "Open Water Foundation, https://openwaterfoundation.org");
        this.pluginProperties.put("Version", PluginMeta.VERSION);
        // Set the location of the Jar file, which is useful to confirm what was loaded.
        try {
        	this.pluginProperties.put("JarFile",
        		this.getClass()
                .getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI()
                .getPath() );
        }
        catch ( Exception e ) {
        	// Backup in case the above does not work.
            String classFile = this.getName().replace('.', '/') + ".class";
            String resource = this.getClass().getClassLoader().getResource(classFile).toString();
        	this.pluginProperties.put("JarFile",resource);
        }

        // Create the authentication token that will be used for the session.
        createAuthenticationToken ();

	    // Read global data used throughout the session:
	    // - in particular a cache of the TimeSeriesCatalog used for further queries

	    readGlobalData();
	}

	/**
	 * Append the offset query parameter to the URL.
	 * This should be called with the 'limit' parameter in the URL.
	 * @param urlString the initial URL, which should contain the end point
	 * @return the updated URL
	 */
	private String appendOffsetQueryParameter ( String urlString, int offset ) {
		String sep = "?";
		if ( urlString.contains("?") ) {
			// An initial query parameter has been added so will use &.
			sep = "&";
		}
		urlString = urlString + sep + "offset=" + offset;
		return urlString;
	}

	/**
	 * Append standard query parameters to the request URL.
	 * @param urlString the initial URL, which should contain the end point
	 * @return the updated URL
	 */
	private String appendStandardQueryParameters ( String urlString ) {
		String sep = "?";
		if ( urlString.contains("?") ) {
			// An initial query parameter has been added so will use &.
			sep = "&";
		}
		// Increase the number of objects returned to the maximum.
		urlString = urlString + sep + "limit=" + this.requestLimit;
		return urlString;
	}

	/**
 	* Check the database requirement for DataStoreRequirementChecker interface, for example one of:
 	* <pre>
 	* @require datastore CampbellON-WET version >= 1.5.5
 	* @require datastore CampbellON-WET ?configproperty propname? == Something
 	* @require datastore CampbellON-WET configuration system_id == CO-Company-WET
 	*
 	* @enabledif datastore nsdataws-mhfd version >= 1.5.5
 	* </pre>
 	* @param check a RequirementCheck object that has been initialized with the check text and
 	* will be updated in this method.
 	* @return whether the requirement condition is met, from call to check.isRequirementMet()
 	*/
	public boolean checkRequirement ( RequirementCheck check ) {
		String routine = getClass().getSimpleName() + ".checkRequirement";
		// Parse the string into parts:
		// - calling code has already interpreted the first 3 parts to be able to do this call
		String requirement = check.getRequirementText();
		Message.printStatus(2, routine, "Checking requirement: " + requirement);
		// Get the annotation that is being checked, so messages are appropriate.
		String annotation = check.getAnnotation();
		String [] requireParts = requirement.split(" ");
		// Datastore name may be an original name but a substitute is used, via TSTool command line.
		String dsName = requireParts[2];
		String dsNameNote = ""; // Note to add on messages to help confirm how substitutions are being handled.
		String checkerName = "CloudFrontDataStore";
		if ( !dsName.equals(this.getName())) {
			// A substitute datastore name is being used, such as in testing.
			dsNameNote = "\nCommand file datastore name '" + dsName + "' substitute that is actually used is '" + this.getName() + "'";
		}
		if ( requireParts.length < 4 ) {
			check.setIsRequirementMet(checkerName, false, "Requirement does not contain check type as one of: version, configuration, "
				+ "for example: " + annotation + " datastore nsdataws-mhfd version...");
			return check.isRequirementMet();
		}
		String checkType = requireParts[3];
		if ( checkType.equalsIgnoreCase("configuration") ) {
			// Checking requirement of form:
			// 0        1         2             3             4         5  6
			// @require datastore nsdataws-mhfd configuration system_id == CO-District-MHFD
			String propertyName = requireParts[4];
			String operator = requireParts[5];
			String checkValue = requireParts[6];
			// Get the configuration table property of interest:
			// - currently only support checking system_id
			if ( propertyName.equals("system_id") ) {
				// Know how to handle "system_id" property.
				if ( (checkValue == null) || checkValue.isEmpty() ) {
					// Unable to do check.
					check.setIsRequirementMet ( checkerName, false, "'system_id' value to check is not specified in the requirement." + dsNameNote );
					return check.isRequirementMet();
				}
				else {
					// TODO smalers 2023-01-03 need to evaluate whether CampbellON has configuration properties.
					//String propertyValue = readConfigurationProperty(propertyName);
					String propertyValue = "";
					if ( (propertyValue == null) || propertyValue.isEmpty() ) {
						// Unable to do check.
						check.setIsRequirementMet ( checkerName, false, "CampbellON configuration 'system_id' value is not defined in the database." + dsNameNote );
						return check.isRequirementMet();
					}
					else {
						if ( StringUtil.compareUsingOperator(propertyValue, operator, checkValue) ) {
							check.setIsRequirementMet ( checkerName, true, "CampbellON configuration property '" + propertyName + "' value (" + propertyValue +
								") does meet the requirement: " + operator + " " + checkValue + dsNameNote );
						}
						else {
							check.setIsRequirementMet ( checkerName, false, "CampbellON configuration property '" + propertyName + "' value (" + propertyValue +
								") does not meet the requirement:" + operator + " " + checkValue + dsNameNote );
						}
						return check.isRequirementMet();
					}
				}
			}
			else {
				// Other properties may not be easy to compare.  Probably need to use "contains" and other operators.
				check.setIsRequirementMet ( checkerName, false, "Check type '" + checkType + "' configuration property '" + propertyName + "' is not supported.");
				return check.isRequirementMet();
			}
		}
		/* TODO smalers 2021-07-29 need to implement, maybe need to define the system ID in the configuration file as a cross check for testing.
		else if ( checkType.equalsIgnoreCase("configproperty") ) {
			if ( parts.length < 7 ) {
				// 'property' requires 7 parts
				throw new RuntimeException( "'configproperty' requirement does not contain at least 7 parts for: " + requirement);
			}
		}
		*/
		else if ( checkType.equalsIgnoreCase("version") ) {
			// Checking requirement of form:
			// 0        1         2             3       4  5
			// @require datastore nsdataws-mhfd version >= 1.5.5
			Message.printStatus(2, routine, "Checking web service version.");
			// Do a web service round trip to check version since it may change with software updates.
			String wsVersion = readVersion();
			if ( (wsVersion == null) || wsVersion.isEmpty() ) {
				// Unable to do check.
				check.setIsRequirementMet ( checkerName, false, "Web service version is unknown (services are down or software problem).");
				return check.isRequirementMet();
			}
			else {
				// Web service versions are strings of format A.B.C.D so can do semantic version comparison:
				// - only compare the first 3 parts
				//Message.printStatus(2, "checkRequirement", "Comparing " + wsVersion + " " + operator + " " + checkValue);
				String operator = requireParts[4];
				String checkValue = requireParts[5];
				boolean verCheck = StringUtil.compareSemanticVersions(wsVersion, operator, checkValue, 3);
				String message = "";
				if ( !verCheck ) {
					message = annotation + " web service version (" + wsVersion + ") does not meet requirement: " + operator + " " + checkValue+dsNameNote;
					check.setIsRequirementMet ( checkerName, verCheck, message );
				}
				else {
					message = annotation + " web service version (" + wsVersion + ") does meet requirement: " + operator + " " + checkValue+dsNameNote;
					check.setIsRequirementMet ( checkerName, verCheck, message );
				}
				return check.isRequirementMet();
			}
		}
		else {
			// Unknown check type.
			check.setIsRequirementMet ( checkerName, false, "Requirement check type '" + checkType + "' is unknown.");
			return check.isRequirementMet();
		}

	}

	/**
	 * Check whether the authentication token is expired if if so, refresh the token.
	 */
	private void checkTokenExpiration() {
		if ( (this.token== null) || this.token.isExpired() ) {
			// Create a new token
			createAuthenticationToken();
		}
	}

	/**
	 * Create the authentication token:
	 * - see: https://docs.campbellcloud.io/api/
	 * - currently a new token is created (don't refresh an expired token)
	 */
    private void createAuthenticationToken () {
    	String routine = getClass().getSimpleName() + ".createAuthenticationToken";
   		URL url = null;
   		//private static String TOKENS_URL = "https://iot.campbell-cloud.com/api/v1/tokens";
   		List<String> urlStringList = new ArrayList<>();
   		// Define the URLs for the 'tokens' service:
   		// - add the CampbellON end point and the legacy Campbell Cloud end point
   		// - the CampbellON end point worked OK for SRBC but not San Bernardino County
   		// - test using both but it may just be that customer support needs to fix it
   		urlStringList.add(getServiceRootURI() + "tokens");
   		urlStringList.add("https://iot.campbell-cloud.com/api/v1/tokens");
   		// Set the following to true if debugging.
   		boolean debugToken = false;
   		// Count of URLs tried, 1+.
   		int urlCount = 0;
   		for ( String urlString : urlStringList ) {
   			++urlCount;
    		try {
    			//String urlString = TOKENS_URL;
    			//url = new URL(TOKENS_URL);
    			url = new URL(urlString);
    		}
    		catch ( MalformedURLException e ) {
    			// This should not happen because it is a basic URL.
    			Message.printWarning(3,routine,"The CampbellON 'tokens' URL (" + urlString + ") is invalid.");
    			continue;
    		}
    		// Used to read standard output or standard error:
    		// - close in the finally clause
    		HttpURLConnection urlConnection = null;
			InputStream stream = null;
    		try {
    			urlConnection = (HttpURLConnection)url.openConnection();
    			urlConnection.setRequestMethod("POST");
				urlConnection.setRequestProperty("Content-Type", "application/json");
    			urlConnection.setDoOutput(true);

    			// Call the 'connect' method to explicitly fire the request.
    			// Check the response code immediately in case it was a redirect.
   				urlConnection.connect();

   				String userName = getProperty("UserName");
   				if ( (userName == null) || userName.isEmpty() ) {
   					userName = "UNKNOWN";
   				}
   				String password = getProperty("Password");
   				if ( (password == null) || password.isEmpty() ) {
   					password = "UNKNOWN";
   				}
   				String payload = "{"
					+ "\"username\" : \"" + userName + "\", "
					+ "\"password\" : \"" + password + "\", "
   					+ "\"client_id\" : \"cloud\", "
   					+ "\"grant_type\": \"password\""
   					+ " }";

   				// Only use this for development.
   				if ( debugToken ) {
   					Message.printStatus(2,routine,"Payload: " + payload);
   				}

   				// Set the payload for the POST.
  				OutputStreamWriter outputStream = new OutputStreamWriter(urlConnection.getOutputStream());
    			outputStream.write(payload);
    			outputStream.flush();
    			outputStream.close();

   				// Get the response code:
   				// - if 3xx, loop again to follow the redirect
   				int responseCode = urlConnection.getResponseCode();
   				if ( (responseCode == HttpURLConnection.HTTP_MOVED_TEMP) ||
					(responseCode == HttpURLConnection.HTTP_MOVED_PERM) ||
					(responseCode == HttpURLConnection.HTTP_SEE_OTHER) ) {
   					// Redirect.
   					if ( urlCount == urlStringList.size() ) {
   						Message.printWarning(3,routine,"Don't know how to handle URL redirect for token request - unable to get the CampbellON token.");
   					}
   					else {
   						Message.printWarning(3,routine,"Don't know how to handle URL redirect for token request - will try the Campbell Cloud API.");
   					}
   				}
   				else if ( responseCode != 200 ) {
   					// Error.
   					stream = (responseCode >= 400) ? urlConnection.getErrorStream() : urlConnection.getInputStream();

   					if ( stream != null ) {
   			    		try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, "utf-8"))) {
   			        		StringBuilder response = new StringBuilder();
   			        		String line;
   			        		while ((line = br.readLine()) != null) {
   			            		response.append(line.trim());
   			        		}
						   	Message.printStatus(2, routine, "Error response for 'tokens' (formatted)=" + response);
   			    		}
   					}
   					if ( urlCount == urlStringList.size() ) {
   						Message.printWarning(3,routine,"Response code for 'tokens' request (" + urlString + ") was " + responseCode
   							+ " - unable to get the CampbellON token.");
   					}
   					else {
   						Message.printWarning(3,routine,"Response code for 'tokens' request (" + urlString + ") was " + responseCode
   							+ " - will try the Campbell Cloud API.");
   					}
   				}
   				else {
   					// Success:
   					// - process the output:
   					// - the JSON format is similar to:
   					//   {
   				    //      "not-before-policy" : 0,^
   					//      "access_token" : "eyJhbGci....",
   					//      "refresh_token" : "eyJhbGc....",
   					//      "refresh_expires_in" : 2400,
   					//      "token_type" : "Bearer",
   					//      "expires_in" : 2400
   					//   }
 					Message.printWarning(3,routine,"Response code for 'tokens' request (" + urlString + ") was " + responseCode);
   					stream = (responseCode >= 400) ? urlConnection.getErrorStream() : urlConnection.getInputStream();

   					if ( stream != null ) {
   			    		try ( BufferedReader br = new BufferedReader(new InputStreamReader(stream, "utf-8")) ) {
   			        		StringBuilder response = new StringBuilder();
   			        		String line;
   			        		while ((line = br.readLine()) != null) {
   			            		response.append(line.trim());
   			        		}
   			        		// Set the following to true if need to debug authentication:
   			        		// - handle separately than the datastore 'Debug=true'
   			        		if ( debugToken ) {
   			        			// The following logs JSON without formatting.
   			        			//Message.printStatus ( 2, routine, "Response for 'tokens': " + response );
   			        			// The following logs JSON with formatting.
						    	ObjectMapper outputMapper = new ObjectMapper();
						    	String prettyJson = outputMapper.writerWithDefaultPrettyPrinter()
						    		.writeValueAsString(outputMapper.readTree(response.toString()));
						    	Message.printStatus(2, routine, "Response for 'tokens' (formatted)=" + prettyJson);
   			        		}

   			        		// Convert the response JSON to an object.
   			        		ObjectMapper mapper = new ObjectMapper();
   			        		this.token = mapper.readValue(response.toString(), Token.class);
   			        		// If successful, break out of the loop.
   			        		break;
   			    		}
   					}
   				}
    		}
    		catch ( Exception e ) {
    			if ( urlCount == urlStringList.size() ) {
    				Message.printWarning(3,routine,
    					"Requesting a CampbellON token generated an exception - unable to determine the CampbellON session token.");
    			}
    			else {
    				Message.printWarning(3,routine,
    					"Requesting a CampbellON token generated an exception - will try the Campbell Cloud API.");
    			}
    			// Print the exception in any case.
    			Message.printWarning(3,routine,e);
    		}
    		finally {
    			if ( stream != null ) {
    				try {
    					stream.close();
    				}
    				catch ( IOException e ) {
    				}
    			}
    			if ( urlConnection != null ) {
    				urlConnection.disconnect();
    			}
    		}
   		}
    }

	/**
	 * Create a time series input filter, used to initialize user interfaces.
	 * @return a time series input filter for CampbellON time series catalog queries
	 */
	public InputFilter_JPanel createTimeSeriesListInputFilterPanel () {
		CampbellON_TimeSeries_InputFilter_JPanel ifp = new CampbellON_TimeSeries_InputFilter_JPanel(this, 4);
		return ifp;
	}

	/**
	 * Create a time series list table model given the desired data type, time step (interval), and input filter.
	 * The datastore performs a suitable query and creates objects to manage in the time series list.
	 * @param dataType time series data type to query, controlled by the datastore
	 * @param timeStep time interval to query, controlled by the datastore
	 * @param ifp input filter panel that provides additional filter options
	 * @return a TableModel containing the defined columns and rows.
	 */
	@SuppressWarnings("rawtypes")
	public JWorksheet_AbstractRowTableModel createTimeSeriesListTableModel(String dataType, String timeStep, InputFilter_JPanel ifp ) {
		// First query the database for the specified input.
		List<TimeSeriesCatalog> tsmetaList = readTimeSeriesMeta ( dataType, timeStep, ifp );
		return getTimeSeriesListTableModel(tsmetaList);
	}

	/**
	 * Determine the read end based on the requested readEnd:
	 * - default the time zone to the computer time if not specified.
	 * @param readEnd original read end from global input period or command parameter
	 * @return the read end as requested, with requested time zone
	 */
	private DateTime determineReadEndRequested ( DateTime readEnd ) {
		String routine = getClass().getSimpleName() + ".determineReadEndRequested";
		DateTime readEndRequested = null;
		if ( readEnd == null ) {
			// Read end was not specified:
			// - use the current time, round forward to 5 minutes
			readEndRequested = new DateTime ( DateTime.DATE_CURRENT );
			// The timezone from the computer is used.
			// Round forward to five minutes.
			readEndRequested.round(1, TimeInterval.MINUTE, 5);
			Message.printStatus(2, routine, "Using default read end (current time rounded forward to 5 minutes), with computer timezone: " + readEndRequested );
		}
		else {
			// Read end was specified:
			// - make sure that the time zone is set in a copy of the DateTime
			readEndRequested = new DateTime(readEnd);
			if ( (readEndRequested.getTimeZoneAbbreviation() == null) || readEndRequested.getTimeZoneAbbreviation().isEmpty() ) {
				// No time zone in the read start so use the computer time zone:
				// - the timezone may have been set in the ReadCampbellON command but not if a TSID
				String computerTimezone = ZoneId.systemDefault().getId();
				readEndRequested.setTimeZone(computerTimezone);
				Message.printStatus(2, routine, "Using specified read end with computer timezone: " + readEndRequested );
			}
			else {
				Message.printStatus(2, routine, "Using specified read end with specified timezone: " + readEndRequested );
			}
		}
		return readEndRequested;
	}

	/**
	 * Determine the read end in UTC based on the requested read end.
	 * @param readEndRequested the requested read end, with timezone specified
	 * @return the read end as requested, with UTC time zone
	 */
	private DateTime determineReadEndUTC ( DateTime readEndRequested ) {
		String routine = getClass().getSimpleName() + ".determineReadEndUTC";
		// Create a ZonedDateTime using the values in readEndRequested.
		ZonedDateTime zonedDateTime = readEndRequested.toZonedDateTime(null);
		// Get a LocalDateTime in UTC.
		ZonedDateTime utcDateTime = zonedDateTime.withZoneSameInstant(ZoneId.of("UTC"));
		// Create a new DateTime with the values from the LocalDateTime and the same precision as the original readEndRequested.
		int behavior = (int)readEndRequested.getBehaviorFlag();
		DateTime readEndUTC = new DateTime ( utcDateTime, behavior, null );
		Message.printStatus(2, routine, "Using specified read end with timezone UTC: " + readEndUTC );
		return readEndUTC;
	}

	/**
	 * Determine the read start based on the requested readStart:
	 * - default the time zone to the computer time if not specified.
	 * @param readStart original read start from global input period or command parameter
	 * @return the read start as requested, with requested time zone
	 */
	private DateTime determineReadStartRequested ( DateTime readStart ) {
		String routine = getClass().getSimpleName() + ".determineReadStartRequested";
		DateTime readStartRequested = null;
		if ( readStart == null ) {
			// Read start was not specified:
			// - use the current time, subtract 30 days, and round back to 5 minutes
			readStartRequested = new DateTime ( DateTime.DATE_CURRENT );
			// The timezone from the computer is used.
			readStartRequested.addDay(-30);
			// Round down to five minutes.
			readStartRequested.round(-1, TimeInterval.MINUTE, 5);
			Message.printStatus(2, routine, "Using default read start (30 days earlier rounded back to 5 minutes), with computer timezone: " + readStartRequested );
		}
		else {
			// Read start was specified:
			// - make sure that the time zone is set in a copy of the DateTime
			readStartRequested = new DateTime(readStart);
			if ( (readStartRequested.getTimeZoneAbbreviation() == null) || readStartRequested.getTimeZoneAbbreviation().isEmpty() ) {
				// No time zone in the read start so use the computer time zone:
				// - the timezone may have been set in the ReadCampbellON command but not if a TSID
				String computerTimezone = ZoneId.systemDefault().getId();
				readStartRequested.setTimeZone(computerTimezone);
				Message.printStatus(2, routine, "Using specified read start with computer timezone: " + readStartRequested );
			}
			else {
				Message.printStatus(2, routine, "Using specified read start with timezone: " + readStartRequested );
			}
		}
		return readStartRequested;
	}

	/**
	 * Determine the read start in UTC based on the requested read start.
	 * @param readStartRequested the requested read start, with timezone specified
	 * @return the read start as requested, with UTC time zone
	 */
	private DateTime determineReadStartUTC ( DateTime readStartRequested ) {
		String routine = getClass().getSimpleName() + ".determineReadStartUTC";
		// Create a ZonedDateTime using the values in readStartRequested.
		ZonedDateTime zonedDateTime = readStartRequested.toZonedDateTime(null);
		// Get a LocalDateTime in UTC.
		ZonedDateTime utcDateTime = zonedDateTime.withZoneSameInstant(ZoneId.of("UTC"));
		// Create a new DateTime with the values from the LocalDateTime and the same precision as the original readStartRequested.
		int behavior = (int)readStartRequested.getBehaviorFlag();
		DateTime readStartUTC = new DateTime ( utcDateTime, behavior, null );
		Message.printStatus(2, routine, "Using specified read start with timezone UTC: " + readStartUTC );
		return readStartUTC;
	}

	/**
 	* Get the properties for the plugin.
 	* A copy of the properties map is returned so that calling code cannot change the properties for the plugin.
 	* @return plugin properties map.
 	*/
	public Map<String,Object> getPluginProperties () {
		Map<String,Object> pluginProperties = new LinkedHashMap<>();
		// For now the properties are all strings so it is easy to copy.
    	for (Map.Entry<String, Object> entry : this.pluginProperties.entrySet()) {
        	pluginProperties.put(entry.getKey(),
                    	entry.getValue());
    	}
		return pluginProperties;
	}

	/**
	 * Indicate whether the datastore provides a time series input filter.
	 * This datastore does provide an input filter panel.
	 */
	public boolean providesTimeSeriesListInputFilterPanel () {
		return true;
	}

	/**
	 * Return the list of cached Station.
	 * @return the list of cached Station
	 */
	public List<Station> getStationList () {
		return this.stationList;
	}

	/**
	 * Return the list of time series catalog.
	 * @param readData if false, return the global cached data, if true read the data and reset in the cache
	 */
	public List<TimeSeriesCatalog> getTimeSeriesCatalog(boolean readData) {
		if ( readData ) {
			String dataTypeReq = null;
			String dataIntervalReq = null;
    		InputFilter_JPanel ifp = null;
			this.tscatalogList = readTimeSeriesCatalog ( dataTypeReq, dataIntervalReq, ifp );
		}
		return this.tscatalogList;
	}

	/**
 	* Return the comments for a time series in the table model.
 	* The comments are added as commands prior to the TSID comment.
 	* @param tableModel the table model from which to extract data
 	* @param row the displayed table row, may have been sorted
 	* @return a list of comments (return null or an empty list to not add comments to commands).
 	* A single comment is returned.
 	*/
	public List<String> getTimeSeriesCommentsFromTableModel ( @SuppressWarnings("rawtypes") JWorksheet_AbstractRowTableModel tableModel, int row ) {
    	CampbellON_TimeSeries_TableModel tm = (CampbellON_TimeSeries_TableModel)tableModel;
    	// Should not have any nulls.
    	List<String> comments = new ArrayList<>();
    	StringBuilder commentBuilder = new StringBuilder();
    	String stationName = (String)tableModel.getValueAt(row,tm.COL_STATION_NAME);
    	String datastreamId = (String)tableModel.getValueAt(row,tm.COL_DATASTREAM_ID);
    	String assetModel = (String)tableModel.getValueAt(row,tm.COL_ASSET_MODEL);
    	String assetDescription = (String)tableModel.getValueAt(row,tm.COL_ASSET_DESCRIPTION);
    	commentBuilder.append(stationName);
    	commentBuilder.append(", ");
    	commentBuilder.append(assetModel);
    	commentBuilder.append(" ");
    	commentBuilder.append(assetDescription);
    	commentBuilder.append(", datastream=");
    	commentBuilder.append(datastreamId);
    	comments.add(commentBuilder.toString() );
    	return comments;
	}

	/**
	 * This version is required by TSTool UI.
	 * Return the list of time series data interval strings.
	 * @param dataType data type string to filter the list of data intervals.
	 * If null, blank, or "*" the data type is not considered when determining the list of data intervals.
	 */
	public List<String> getTimeSeriesDataIntervalStrings(String dataType) {
		boolean includeWildcards = true;
		return getTimeSeriesDataIntervalStrings(dataType, includeWildcards);
	}

	/**
	 * This version is required by TSTool UI.
	 * Return the list of time series data interval strings.
	 * Interval strings match TSTool conventions such as NewTimeSeries command, which uses "1Hour" rather than "1hour".
	 * This should result from calls like:  TimeInterval.getName(TimeInterval.HOUR, 0)
	 * @param dataType data type string to filter the list of data intervals.
	 * If null, blank, or "*" the data type is not considered when determining the list of data intervals.
	 * @includeWildcards if true, include "*" wildcard.
	 */
	public List<String> getTimeSeriesDataIntervalStrings(String dataType, boolean includeWildcards ) {
		String routine = getClass().getSimpleName() + ".getTimeSeriesDataIntervalStrings";
		List<String> dataIntervals = new ArrayList<>();
		Message.printStatus(2, routine, "Getting interval strings for data type \"" + dataType + "\"");

		// Only check datatype if not a wildcard.
		boolean doCheckDataType = false;
		if ( (dataType != null) && !dataType.isEmpty() && !dataType.equals("*") ) {
			doCheckDataType = true;
			if ( dataType.contains(" - ") ) {
				// Remove the trailing count:
				//   Datatupe - Count
				int pos = dataType.indexOf(" - ");
				if ( pos > 0 ) {
					dataType = dataType.substring(0,pos);
				}
			}
		}

		// Use the cached time series catalog read at startup.
		List<TimeSeriesCatalog> tscatalogList = getTimeSeriesCatalog(false);
		Message.printStatus(2, routine, "  Have " + tscatalogList.size() + " cached time series from the catalog.");
		for ( TimeSeriesCatalog tscatalog : tscatalogList ) {
			if ( doCheckDataType ) {
				// Only check the first part of the data type, which is the 'stationparameter_no'.
				if ( !dataType.equals(tscatalog.getDataType())) {
					// Data type does not match 'stationparameter_no'.
					continue;
				}
			}
			// Only add the interval if not already in the list.
			if ( !StringUtil.isInList(dataIntervals, tscatalog.getDataInterval())) {
				dataIntervals.add(tscatalog.getDataInterval());
			}
		}

		// Sort the intervals:
		// - TODO smalers need to sort by time
		Collections.sort(dataIntervals,String.CASE_INSENSITIVE_ORDER);

		if ( includeWildcards ) {
			// Always allow querying list of time series for all intervals:
			// - always add so that people can get a full list
			// - adding at top makes it easy to explore data without having to scroll to the end

			dataIntervals.add("*");
			if ( dataIntervals.size() > 1 ) {
				// Also add at the beginning to simplify selections:
				// - could check for a small number like 5 but there should always be a few
				dataIntervals.add(0,"*");
			}
		}

		return dataIntervals;
	}

	/**
	 * Return the list of time series data type strings.
	 * This is the version that is required by TSTool UI.
	 * These strings are the same as the datastream field.
	 * @param dataInterval data interval from TimeInterval.getName(TimeInterval.HOUR,0) to filter the list of data types.
	 * If null, blank, or "*" the interval is not considered when determining the list of data types (treat as if "*").
	 */
	public List<String> getTimeSeriesDataTypeStrings(String dataInterval) {
		boolean includeWildcards = true;
		return getTimeSeriesDataTypeStrings(dataInterval, includeWildcards );
	}

	/**
	 * Return the list of time series data type strings.
	 * These strings are the same as the datastream field.
	 */
	public List<String> getTimeSeriesDataTypeStrings(String dataInterval, boolean includeWildcards ) {
		//String routine = getClass().getSimpleName() + ".getTimeSeriesDataTypeStrings";
		// Map to count how many time series for each daa type.
		Map<String,Integer> countMap = new HashMap<>();

		List<String> dataTypes = new ArrayList<>();

		// Get the cached list of time series catalog objects.
		List<TimeSeriesCatalog> tscatalogList = getTimeSeriesCatalog(false);

		// Create the data type list:
		// - use the global TimeSeriesCatalog to get the data type.
		boolean found = false;
		if ( tscatalogList != null ) {
			for ( TimeSeriesCatalog tscatalog : tscatalogList ) {
				String tscatalogDataType = tscatalog.getDataType();
				// Update the count.
				Integer count = countMap.get(tscatalogDataType);
				if ( count == null ) {
					count = Integer.valueOf(1);
				}
				else {
					// Increment the count.
					count = Integer.valueOf(count + 1);
				}
				countMap.put(tscatalogDataType, count);
				found = false;
				for ( String dataType : dataTypes ) {
					//if ( stationParameterName.equals(dataType) ) {
					if ( tscatalogDataType.equals(dataType) ) {
						found = true;
						break;
					}
				}
				if ( !found ) {
					//Message.printStatus(2, routine, "Adding data type \"" + tscatalogDataType + "\"");
					dataTypes.add(tscatalogDataType);
				}
			}
		}

		// Add the count to the data types.
		boolean includeCount = true;
		if ( includeCount ) {
			int i = -1;
			for ( String dataType : dataTypes ) {
				++i;
				Integer count = countMap.get(dataType);
				if ( count == null ) {
					dataType += " - 0";
				}
				else {
					dataType += " - " + count;
				}
				dataTypes.set(i, dataType);
			}
		}

		// Sort the names.
		Collections.sort(dataTypes, String.CASE_INSENSITIVE_ORDER);

		if ( includeWildcards ) {
			// Add wildcard at the front and end - allows querying all data types for the location:
			// - always add so that people can get a full list
			// - adding at the top makes it easy to explore data without having to scroll to the end

			dataTypes.add("*");
			dataTypes.add(0,"*");
		}

		return dataTypes;
	}

	/**
 	* Return the identifier for a time series in the table model.
 	* The TSIdent parts will be uses as TSID commands.
 	* @param tableModel the table model from which to extract data
 	* @param row the displayed table row, may have been sorted
 	* @return a time series identifier that can be used for a TSID command
 	*/
	public TSIdent getTimeSeriesIdentifierFromTableModel( @SuppressWarnings("rawtypes") JWorksheet_AbstractRowTableModel tableModel, int row ) {
		//String routine = getClass().getSimpleName() + ".getTimeSeriesIdentifierFromTableModel";
    	CampbellON_TimeSeries_TableModel tm = (CampbellON_TimeSeries_TableModel)tableModel;
    	// Should not have any nulls.
    	//String locId = (String)tableModel.getValueAt(row,tm.COL_LOCATION_ID);
    	String source = (String)tableModel.getValueAt(row,tm.COL_DATA_SOURCE); // Default, may add agency or organization later.
    	String dataType = (String)tableModel.getValueAt(row,tm.COL_DATA_TYPE);
    	String interval = (String)tableModel.getValueAt(row,tm.COL_DATA_INTERVAL);
    	String scenario = "";
    	String inputName = ""; // Only used for files.
    	TSIdent tsid = null;
    	boolean useTsid = false;
		String datastoreName = this.getName();
		String locId = "";
    	if ( useTsid ) {
    		// Use the LocType and ts_id.
   			locId = "ts_id:" + tableModel.getValueAt(row,tm.COL_TSID);
    	}
    	else {
    		// Use the station ID for the location.
   			locId = "" + tableModel.getValueAt(row,tm.COL_STATION_ID);
    	}
    	try {
    		tsid = new TSIdent(locId, source, dataType, interval, scenario, datastoreName, inputName );
    	}
    	catch ( Exception e ) {
    		throw new RuntimeException ( e );
    	}
    	return tsid;
	}

    /**
     * Get the CellRenderer used for displaying the time series in a TableModel.
     */
    @SuppressWarnings("rawtypes")
	public JWorksheet_AbstractExcelCellRenderer getTimeSeriesListCellRenderer(JWorksheet_AbstractRowTableModel tableModel) {
    	return new CampbellON_TimeSeries_CellRenderer ((CampbellON_TimeSeries_TableModel)tableModel);
    }

    /**
     * Get the TableModel used for displaying the time series.
     */
    @SuppressWarnings({ "rawtypes", "unchecked" })
	public JWorksheet_AbstractRowTableModel getTimeSeriesListTableModel(List<? extends Object> data) {
    	return new CampbellON_TimeSeries_TableModel(this,(List<TimeSeriesCatalog>)data);
    }

	/**
 	* Read the asset list objects from the "/assets" service.
 	* The JSON looks like the following:
 	* <pre>
 [
  {
    "id": "ef8d612a-796c-4a61-94ff-fdf76dc96ff1",
    "created_by": "53c59382-87e7-4bdc-9323-5aafddeca743",
    "updated_by": "00000000-0000-4000-0000-000000000002",
    "metadata": {
      "model": "aspen10",
      "description": "Cactus Hill test site",
      "configuration": {
        "communication_threshold": 60,
        "timezone": "Etc/UTC"
      },
      "$profile": "aspen10",
      "status": "active",
      "maint_mode": false,
      "auto_update": {
        "os": true,
        "recipe": false,
        "os_version": "",
        "recipe_version": ""
      },
      "manufacturer": "Campbell Scientific",
      "name": "WET test ",
      "$version": 1,
      "state": {
        "RecipeVer": "01981f38-eb70-7455-ad9a-c0e35774aa3c",
        "Version": "1.5.0",
        "RevBoard": "0.00",
        "ProgSignature": 51122,
        "ProgState": "Running",
        "SensorAddr": "0",
        "GNSSLat": 40.58948,
        "GNSSLon": -104.9069,
        "Model": "ASPEN10-CELL",
        "OSDate": "04/14/2025",
        "OSVersion": "ASPEN10.1.5.0",
        "CellICCID": "89320420000006690703",
        "CellIMEI": "863859045563348",
        "StartTime": "2025-09-03T21:29:50.000383",
        "CellMSISDN": "",
        "CellVersion": "BG95M2LAR02A04_01.007.01.007",
        "SerialNumber": "1076696797",
        "CompileResults": "CPU:recipe.crb -- Compiled OK.\r\n",
        "SensorVersion": "",
        "GNSSFix": "3D Fix",
        "Sensor": "013CampbellCS45X 004SN=14013507",
        "RunSignature": 3587,
        "OSSignature": 50028,
        "RecipeName": "CS45X Recipe (004)",
        "RecipeID": "eeea7edd-095e-4fc5-ada0-04c4f1231e33",
        "BattType": "PN35360_PHD26650_35L_1S2P_7200",
        "GNSSAlt": 1595.6
      },
      "uid": "7G2L-W48V-SXBR",
      "serial": "7G2L-W48V-SXBR"
    },
    "updated_ts": 1758145740358,
    "created_ts": 1756916477809
  }
]
 	* </pre>
 	* @return the list of Asset objects
 	*/
	private List<Asset> readAssetList() throws IOException {
		String routine = getClass().getSimpleName() + ".readAssetList";
		checkTokenExpiration();
		String urlString0 = getServiceRootURI() + "organizations/" + this.organizationId + "/assets";
		urlString0 = appendStandardQueryParameters(urlString0);

		List<Asset> assetList = new ArrayList<>();

		String urlStringEncoded = urlString0;
		MultiKeyStringDictionary requestProperties = new MultiKeyStringDictionary();
		requestProperties.add("Authorization", "Bearer " + this.token.getAccessToken());
		if ( this.debug ) {
			//Message.printStatus(2, routine, "Reading asset list using token: " + this.token.getAccessToken());
		}
		int timeoutSeconds = 300;
		int offset = 0;
		int requestCount = 0;
		// Loop until all the data pages have been read.
		while ( true ) {
			++requestCount;
			if ( requestCount > 1 ) {
				offset += this.requestLimit;
			}
			String urlString = appendOffsetQueryParameter ( urlStringEncoded, offset );
			Message.printStatus(2, routine, "Reading asset list (offset=" + offset + ", limit=" + this.requestLimit + ") : " + urlString);
			UrlReader urlReader = new UrlReader(urlString, requestProperties, null, timeoutSeconds*1000 );
			UrlResponse urlResponse = null;
			try {
				urlResponse = urlReader.read();
			}
			catch ( Exception e ) {
				Message.printWarning(3, routine, "Error reading 'assets' using \"" + urlString + "\".");
				Message.printWarning(3, routine, e);
				throw new RuntimeException(e);
			}
			if ( urlResponse.hadError() ) {
				// TODO smalers 2020-06-12 would be nice to not catch this immediately.
				throw new RuntimeException ( "Reading URL returned error (code=" + urlResponse.getResponseCode()
					+ "): " + urlResponse.getResponseError() );
			}
			else if ( urlResponse.getResponseCode() != 200 ) {
				throw new RuntimeException ( "Reading URL returned error code: " + urlResponse.getResponseCode() );
			}
			else {
				// Parse the JSON response into objects.
				ObjectMapper mapper = new ObjectMapper();
				// Not needed.
				//mapper.registerModule(new JavaTimeModule());
				String responseJson = urlResponse.getResponse();
				Message.printStatus(2, routine, "JSON response has length = " + responseJson.length());
				try {
					if ( this.debug ) {
						// The following logs JSON with no formatting.
						//Message.printStatus(2, routine, "Response=" + responseJson);
						// The following logs JSON with formatting.
						ObjectMapper outputMapper = new ObjectMapper();
						String prettyJson = outputMapper.writerWithDefaultPrettyPrinter()
							.writeValueAsString(outputMapper.readTree(responseJson));
						Message.printStatus(2, routine, "Response (formatted)=" + prettyJson);
					}
					List<Asset> assetList0 = mapper.readValue(responseJson, new TypeReference<List<Asset>>(){});
					Message.printStatus(2, routine, "  Read " + assetList0.size() + " assets.");
					assetList.addAll(assetList0);
					if ( assetList0.size() < this.requestLimit ) {
						// Have read all the paged data.
						break;
					}
					Message.printStatus(2, routine, "Read " + assetList.size() + " assets.");
				}
				catch ( Exception e ) {
					Message.printWarning(3, routine, "Error reading 'assets' using \"" + urlString + "\".");
					Message.printWarning(3, routine, e);
					throw new RuntimeException(e);
				}
			}
		}

		// Sort on the name.
		//Collections.sort(assetList, new AssetComparator());

		// Clean the data.
		Asset.cleanData ( assetList );

		return assetList;
	}

	/**
 	* Read the datastream objects from the "/stations" service.
 	* The JSON looks like the following:
 	* <pre>
 [
  {
    "station_id": "1bfdaf3d-f921-4fcd-88bf-33e8dabd5be2",
    "created_ts": 1695669740067,
    "created_by": "b7f5814f-df9d-43e2-b790-a6209cd84bb8",
    "metadata": {
      "status": "active",
      "aggregate_func": null,
      "table": "ClimaVUE50",
      "alias": "record@climavue50",
      "$version": 1,
      "$profile": "datastream",
      "field": "record"
    },
    "asset_id": "e4256734-c1a3-43b9-a7a1-62f040fd59d6",
    "organization_id": "867e3a14-7614-47a2-a5fa-73e831cfc170",
    "id": "018acdca-e223-7405-a060-b23851d878b3"
  },
  ...
]
 	* </pre>
 	* @return the list of Station objects
 	*/
	private List<Datastream> readDatastreamList() throws IOException {
		String routine = getClass().getSimpleName() + ".readDatastreamList";
		checkTokenExpiration();
		String urlString0 = getServiceRootURI() + "organizations/" + this.organizationId + "/datastreams";
		urlString0 = appendStandardQueryParameters(urlString0);

		List<Datastream> datastreamList = new ArrayList<>();

		String urlStringEncoded = urlString0;
		MultiKeyStringDictionary requestProperties = new MultiKeyStringDictionary();
		requestProperties.add("Authorization", "Bearer " + this.token.getAccessToken());
		if ( this.debug ) {
			//Message.printStatus(2, routine, "Reading datastream list using token: " + this.token.getAccessToken());
		}
		int timeoutSeconds = 300;
		int offset = 0;
		int requestCount = 0;
		// Loop until all the data pages have been read.
		while ( true ) {
			++requestCount;
			if ( requestCount > 1 ) {
				offset += this.requestLimit;
			}
			String urlString = appendOffsetQueryParameter ( urlStringEncoded, offset );
			Message.printStatus(2, routine, "Reading datastream list (offset=" + offset + ", limit=" + this.requestLimit + ") : " + urlString);
			UrlReader urlReader = new UrlReader(urlString, requestProperties, null, timeoutSeconds*1000 );
			UrlResponse urlResponse = null;
			try {
				urlResponse = urlReader.read();
			}
			catch ( Exception e ) {
				Message.printWarning(3, routine, "Error reading 'datastreams' using \"" + urlString + "\".");
				Message.printWarning(3, routine, e);
				throw new RuntimeException(e);
			}
			// Log the header objects.
			/*
			if ( debug ) {
				Map<String,List<String>> responseHeaderMap = urlResponse.getResponseHeaders();
				for (Map.Entry<String, List<String>> entry : responseHeaderMap.entrySet()) {
			    	String name = entry.getKey();
			    	List<String> values = entry.getValue();
			    	Message.printStatus(2, routine, "Reponse header " + name + ": " + values);
				}
			}
			*/
			if ( urlResponse.hadError() ) {
				// TODO smalers 2020-06-12 would be nice to not catch this immediately.
				throw new RuntimeException ( "Reading URL returned error (code=" + urlResponse.getResponseCode()
					+ "): " + urlResponse.getResponseError() );
			}
			else if ( urlResponse.getResponseCode() != 200 ) {
				throw new RuntimeException ( "Reading URL returned error code: " + urlResponse.getResponseCode() );
			}
			else {
				// Parse the JSON response into objects.
				ObjectMapper mapper = new ObjectMapper();
				// Not needed.
				//mapper.registerModule(new JavaTimeModule());
				String responseJson = urlResponse.getResponse();
				Message.printStatus(2, routine, "  JSON response has length = " + responseJson.length());
				try {
					if ( this.debug ) {
						// The following logs JSON without formatting.
						//Message.printStatus(2, routine, "Response=" + responseJson);
						// The following logs JSON with formatting.
						ObjectMapper outputMapper = new ObjectMapper();
						String prettyJson = outputMapper.writerWithDefaultPrettyPrinter()
							.writeValueAsString(outputMapper.readTree(responseJson));
						Message.printStatus(2, routine, "Response (formatted)=" + prettyJson);
					}
					List<Datastream> datastreamList0 = mapper.readValue(responseJson, new TypeReference<List<Datastream>>(){});
					Message.printStatus(2, routine, "  Read " + datastreamList0.size() + " datastreams.");
					datastreamList.addAll(datastreamList0);
					if ( datastreamList0.size() < this.requestLimit ) {
						// Have read all the paged data.
						break;
					}
				}
				catch ( Exception e ) {
					Message.printWarning(3, routine, "Error reading 'datastreams' using \"" + urlString + "\".");
					Message.printWarning(3, routine, e);
					throw new RuntimeException(e);
				}
			}
		}

		// Sort on the name.
		//Collections.sort(datastreamList, new DatastreamComparator());
		return datastreamList;
	}

	/**
 	* Read a datastreams data points from the "/datastreams/{datastreamId}/get-datastream-datapoints" service.
 	* The JSON looks like the following:
 	* <pre>
 	* </pre>
 	* @param datastreamId identifier for the data stream
 	* @param readStart start for data reading, can be in any time zone
 	* @param readEnd end for data reading, can be in any time zone
 	* @param timeout timeout in seconds for web service requests
 	* @param offset the offset to use for paged requests
 	* @return the list of Station objects
 	*/
	private DatastreamDatapoint readDatastreamDatapoint (
		String datastreamId,
		DateTime readStart, DateTime readEnd,
		Integer timeout,
		int offset ) throws IOException {
		String routine = getClass().getSimpleName() + ".readDatastreamDatapoint";
		checkTokenExpiration();
		StringBuilder urlString = new StringBuilder(getServiceRootURI().toString());
   		Message.printStatus(2,routine, "Reading datastream data points from " + readStart + " to " + readEnd );
		urlString.append("organizations/");
		urlString.append(organizationId);
		urlString.append("/datastreams/" + datastreamId);
		urlString.append("/datapoints");
		urlString.append("?startEpoch=" + TimeUtil.toEpochMsUTC(readStart) );
		urlString.append("&endEpoch=" + TimeUtil.toEpochMsUTC(readEnd) );
		urlString.append("&limit=" + this.requestLimitForDatastreamDatapoint ); // Maximum number of points that can be returned.
		urlString.append("&offset=" + offset );

		DatastreamDatapoint datastreamDatapoint = null;

		String urlStringEncoded = urlString.toString();
		MultiKeyStringDictionary requestProperties = new MultiKeyStringDictionary();
		requestProperties.add("Authorization", "Bearer " + this.token.getAccessToken());
		if ( this.debug ) {
			//Message.printStatus(2, routine, "Reading datastream datapoint list using token: " + this.token.getAccessToken());
		}
		int timeoutSeconds = 300;
		if ( timeout != null ) {
			timeoutSeconds = timeout;
		}
		Message.printStatus(2, routine, "Reading datastream list (offset=" + offset +
			", limit=" + this.requestLimitForDatastreamDatapoint + ") : " + urlString);
		UrlReader urlReader = new UrlReader(urlStringEncoded, requestProperties, null, timeoutSeconds*1000 );
		UrlResponse urlResponse = null;
		try {
			urlResponse = urlReader.read();
		}
		catch ( Exception e ) {
			Message.printWarning(3, routine, "Error reading 'datastreams' datapoints using \"" + urlString + "\".");
			Message.printWarning(3, routine, e);
			throw new RuntimeException(e);
		}
		if ( urlResponse.hadError() ) {
			// TODO smalers 2020-06-12 would be nice to not catch this immediately.
			throw new RuntimeException ( "Reading URL returned error (code=" + urlResponse.getResponseCode()
				+ "): " + urlResponse.getResponseError() );
		}
		else if ( urlResponse.getResponseCode() != 200 ) {
			throw new RuntimeException ( "Reading URL returned error code: " + urlResponse.getResponseCode() );
		}
		else {
			// Parse the JSON response into objects.
			ObjectMapper mapper = new ObjectMapper();
			// Not needed.
			//mapper.registerModule(new JavaTimeModule());
			String responseJson = urlResponse.getResponse();
			Message.printStatus(2, routine, "JSON response has length = " + responseJson.length());
			try {
				if ( this.debug ) {
					// The following logs JSON without formatting.
					//Message.printStatus(2, routine, "Response=" + responseJson);
					// The following logs JSON with formatting.
					ObjectMapper outputMapper = new ObjectMapper();
					String prettyJson = outputMapper.writerWithDefaultPrettyPrinter()
						.writeValueAsString(outputMapper.readTree(responseJson));
					Message.printStatus(2, routine, "Response (formatted)=" + prettyJson);
				}
				//datastreamDatapointList = mapper.readValue(responseJson, new TypeReference<List<DatastreamDatapoint>>(){});
				datastreamDatapoint = mapper.readValue(responseJson, new TypeReference<DatastreamDatapoint>(){});
			}
			catch ( Exception e ) {
				Message.printWarning(3, routine, "Error reading 'datastreams' datapoint using \"" + urlString + "\".");
				Message.printWarning(3, routine, e);
				throw new RuntimeException(e);
			}
		}

		// Sort on the name.
		//Collections.sort(datastreamList, new DatastreamComparator());
		return datastreamDatapoint;
	}

	/**
	 * Read global data that should be kept in memory to increase performance.
	 * This is called from the constructor.
	 * The following data are read and are available with get() methods:
	 * <ul>
	 * <li>TimeSeriesCatalog - cache used to find time series without re-requesting from the web service</li>
	 * </ul>
	 * If an error is detected, set on the datastore so that TSTool View / Datastores will show the error.
	 * This is usually an issue with a misconfigured datastore.
	 */
	public void readGlobalData () {
		String routine = getClass().getSimpleName() + ".readGlobalData";
		Message.printWarning ( 2, routine, "Reading global data for datastore \"" + getName() + "\"." );

		// Read the asset data.

		try {
			this.assetList = readAssetList();
			Message.printStatus(2, routine, "Read " + this.assetList.size() + " assets for datastore " + getName() + ".");
		}
		catch ( Exception e ) {
			Message.printWarning(3, routine, "Error reading global asset list for datastore " + getName() + " (" + e + ")");
			Message.printWarning(3, routine, e );
		}

		// Read the datastream data.

		try {
			this.datastreamList = readDatastreamList();
			Message.printStatus(2, routine, "Read " + this.datastreamList.size() + " datastream for datastore " + getName() + "." );
		}
		catch ( Exception e ) {
			Message.printWarning(3, routine, "Error reading global datastreamList list for datastore " + getName() + " (" + e + ")");
			Message.printWarning(3, routine, e );
		}

		// Read the measurement classification types:
		// - this does not seem to work

		/*
		try {
			this.measurementClassificationTypeList = readMeasurementClassificationTypeList();
			Message.printStatus(2, routine, "Read " + this.measurementClassificationTypeList.size() + " measurementClassificationTypes." );
		}
		catch ( Exception e ) {
			Message.printWarning(3, routine, "Error reading global measurementClassificationType list (" + e + ")");
			Message.printWarning(3, routine, e );
		}
		*/

		// Read the organization list:
		// - maybe not allowed?

		/*
		try {
			this.organizationList = readOrganizationList();
			Message.printStatus(2, routine, "Read " + this.organizationList.size() + " organizations." );
		}
		catch ( Exception e ) {
			Message.printWarning(3, routine, "Error reading global organization list (" + e + ")");
			Message.printWarning(3, routine, e );
		}
		*/

		// Read the station list.

		try {
			this.stationList = readStationList();
			Message.printStatus(2, routine, "Read " + this.stationList.size() + " stations for datastore " + getName() + "." );
		}
		catch ( Exception e ) {
			Message.printWarning(3, routine, "Error reading global station list for datastore " + getName() + " (" + e + ")");
			Message.printWarning(3, routine, e );
		}

		// Read the variable list:
		// - does not seem to work and not sure if it is useful for anything

		/*
		try {
			this.variableList = readVariableList();
			Message.printStatus(2, routine, "Read " + this.variableList.size() + " variables." );
		}
		catch ( Exception e ) {
			Message.printWarning(3, routine, "Error reading global variable list (" + e + ")");
			Message.printWarning(3, routine, e );
		}
		*/

		// The time series catalog COULD be used more throughout TSTool, such as when reading time series.
		// However, the initial implementation of readTimeSeries reads the list each time.
		// The cached list is used to create choices for the UI in order to ensure fast performance.
		// Therefore the slowdown is only at TSTool startup.
		try {
    		String dataTypeReq = null;
    		String dataIntervalReq = null;
    		InputFilter_JPanel ifp = null;
    		// Read the catalog for all time series.
			this.tscatalogList = readTimeSeriesCatalog ( dataTypeReq, dataIntervalReq, ifp );
			Message.printStatus(2, routine, "Read " + this.tscatalogList.size() + " time series catalog for datastore " + getName() + "." );
		}
		catch ( Exception e ) {
			Message.printWarning(3, routine, "Error reading global time series catalog list for datastore " + getName() + " (" + e + ")");
			Message.printWarning(3, routine, e );
		}
	}

	/**
 	* Read the station list objects from the "/measurementClassificationTypes" service.
 	* The JSON looks like the following:
 	* <pre>
 	*
[
  {
    "metadata": {
      "location": {
        "elevation": 121,
        "longitude": 2.159059712412,
        "latitude": 41.414280730711
      },
      "$profile": "station",
      "$version": 1,
      "name": "Barcelona",
      "assets": [
        "76437aaf-5eee-4be6-9de8-2b4a4868c634"
      ],
      "description": "Campbell Scientific Regional Office"
    },
    "created_by": "cfd003d2-8d2c-4bc6-9eff-0b2ea62b5550",
    "id": "0055a718-2116-48a6-aec2-4dc16a4199bd",
    "created_ts": 1715682647131
  },
  ...
]
 	* </pre>
 	* @return the list of Station objects
 	*/
	private List<MeasurementClassificationType> readMeasurementClassificationTypeList() throws IOException {
		String routine = getClass().getSimpleName() + ".readMeasurementClassificationTypeList";
		checkTokenExpiration();
		String urlString0 = getServiceRootURI() + "organizations/" + this.organizationId + "/measurement-classifications";
		urlString0 = appendStandardQueryParameters(urlString0);

		List<MeasurementClassificationType> measurementClassificationTypeList = new ArrayList<>();

		String urlStringEncoded = urlString0;
		MultiKeyStringDictionary requestProperties = new MultiKeyStringDictionary();
		requestProperties.add("Authorization", "Bearer " + this.token.getAccessToken());
		if ( this.debug ) {
			//Message.printStatus(2, routine, "Reading measurementClassificationType list using token: " + this.token.getAccessToken());
		}
		int timeoutSeconds = 300;
		int offset = 0;
		int requestCount = 0;
		// Loop until all the data pages have been read.
		while ( true ) {
			++requestCount;
			if ( requestCount > 1 ) {
				offset += this.requestLimit;
			}
			String urlString = appendOffsetQueryParameter ( urlStringEncoded, offset );
			Message.printStatus(2, routine, "Reading measurement classification type list (offset=" + offset + ", limit=" + this.requestLimit + ") : " + urlString);
			UrlReader urlReader = new UrlReader(urlString, requestProperties, null, timeoutSeconds*1000 );
			UrlResponse urlResponse = null;
			try {
				urlResponse = urlReader.read();
			}
			catch ( Exception e ) {
				Message.printWarning(3, routine, "Error reading 'measurementClassificationTypes' using \"" + urlString + "\".");
				Message.printWarning(3, routine, e);
				throw new RuntimeException(e);
			}
			if ( urlResponse.hadError() ) {
				// TODO smalers 2020-06-12 would be nice to not catch this immediately.
				throw new RuntimeException ( "Reading URL returned error (code=" + urlResponse.getResponseCode()
					+ "): " + urlResponse.getResponseError() );
			}
			else if ( urlResponse.getResponseCode() != 200 ) {
				throw new RuntimeException ( "Reading URL returned error code: " + urlResponse.getResponseCode() );
			}
			else {
				// Parse the JSON response into objects.
				ObjectMapper mapper = new ObjectMapper();
				// Not needed.
				//mapper.registerModule(new JavaTimeModule());
				String responseJson = urlResponse.getResponse();
				Message.printStatus(2, routine, "JSON response has length = " + responseJson.length());
				try {
					if ( this.debug ) {
						// The following logs JSON without formatting.
						//Message.printStatus(2, routine, "Response=" + responseJson);
						// The following logs JSON with formatting.
						ObjectMapper outputMapper = new ObjectMapper();
						String prettyJson = outputMapper.writerWithDefaultPrettyPrinter()
							.writeValueAsString(outputMapper.readTree(responseJson));
						Message.printStatus(2, routine, "Response (formatted)=" + prettyJson);
					}
					List<MeasurementClassificationType> measurementClassificationTypeList0 =
						mapper.readValue(responseJson, new TypeReference<List<MeasurementClassificationType>>(){});
					Message.printStatus(2, routine, "  Read " + measurementClassificationTypeList0.size() + " measurement classification types.");
					measurementClassificationTypeList.addAll(measurementClassificationTypeList0);
					if ( measurementClassificationTypeList0.size() < this.requestLimit ) {
						// Have read all the paged data.
						break;
					}
				}
				catch ( Exception e ) {
					Message.printWarning(3, routine, "Error reading 'measurementClassificationTypes' using \"" + urlString + "\".");
					Message.printWarning(3, routine, e);
					throw new RuntimeException(e);
				}
			}
		}

		// Sort on the name.
		//Collections.sort(measurementClassificationTypeList, new MeasurementClassificationTypeComparator());
		return measurementClassificationTypeList;
	}

	/**
 	* Read the organization list objects from the "/organizations" service.
 	* The JSON looks like the following:
 	* <pre>
 	* </pre>
 	* @return the list of Station objects
 	*/
	private List<Organization> readOrganizationList() throws IOException {
		String routine = getClass().getSimpleName() + ".readOrganizationList";
		checkTokenExpiration();
		String urlString0 = getServiceRootURI() + "organizations/" + this.organizationId + "/organizations";
		urlString0 = appendStandardQueryParameters(urlString0);

		List<Organization> organizationList = new ArrayList<>();

		String urlStringEncoded = urlString0;
		MultiKeyStringDictionary requestProperties = new MultiKeyStringDictionary();
		requestProperties.add("Authorization", "Bearer " + this.token.getAccessToken());
		if ( this.debug ) {
			//Message.printStatus(2, routine, "Reading organization list using token: " + this.token.getAccessToken());
		}
		int timeoutSeconds = 300;
		int offset = 0;
		int requestCount = 0;
		// Loop until all the data pages have been read.
		while ( true ) {
			++requestCount;
			if ( requestCount > 1 ) {
				offset += this.requestLimit;
			}
			String urlString = appendOffsetQueryParameter ( urlStringEncoded, offset );
			Message.printStatus(2, routine, "Reading measurement organization list (offset=" + offset + ", limit=" + this.requestLimit + ") : " + urlString);
			UrlReader urlReader = new UrlReader(urlString, requestProperties, null, timeoutSeconds*1000 );
			UrlResponse urlResponse = null;
			try {
				urlResponse = urlReader.read();
			}
			catch ( Exception e ) {
				Message.printWarning(3, routine, "Error reading 'organizations' using \"" + urlString + "\".");
				Message.printWarning(3, routine, e);
				throw new RuntimeException(e);
			}
			if ( urlResponse.hadError() ) {
				// TODO smalers 2020-06-12 would be nice to not catch this immediately.
				throw new RuntimeException ( "Reading URL returned error (code=" + urlResponse.getResponseCode()
					+ "): " + urlResponse.getResponseError() );
			}
			else if ( urlResponse.getResponseCode() != 200 ) {
				throw new RuntimeException ( "Reading URL returned error code: " + urlResponse.getResponseCode() );
			}
			else {
				// Parse the JSON response into objects.
				ObjectMapper mapper = new ObjectMapper();
				// Not needed.
				//mapper.registerModule(new JavaTimeModule());
				String responseJson = urlResponse.getResponse();
				Message.printStatus(2, routine, "JSON response has length = " + responseJson.length());
				try {
					if ( this.debug ) {
						// The following logs JSON without formatting.
						//Message.printStatus(2, routine, "Response=" + responseJson);
						// The following logs JSON with formatting.
						ObjectMapper outputMapper = new ObjectMapper();
						String prettyJson = outputMapper.writerWithDefaultPrettyPrinter()
							.writeValueAsString(outputMapper.readTree(responseJson));
						Message.printStatus(2, routine, "Response (formatted)=" + prettyJson);
					}
					List<Organization> organizationList0 = mapper.readValue(responseJson, new TypeReference<List<Organization>>(){});
					Message.printStatus(2, routine, "  Read " + organizationList0.size() + " organizations.");
					organizationList.addAll(organizationList0);
					if ( organizationList0.size() < this.requestLimit ) {
						// Have read all the paged data.
						break;
					}
				}
				catch ( Exception e ) {
					Message.printWarning(3, routine, "Error reading 'organizations' using \"" + urlString + "\".");
					Message.printWarning(3, routine, e);
					throw new RuntimeException(e);
				}
			}
		}
	
		// Sort on the name.
		//Collections.sort(organizationList, new OrganizationComparator());
		return organizationList;
	}

	/**
 	* Read the station list objects from the "/stations" service.
 	* The JSON looks like the following:
 	* <pre>
[
  {
    "metadata": {
      "location": {
        "elevation": 121,
        "longitude": 2.159059712412,
        "latitude": 41.414280730711
      },
      "$profile": "station",
      "$version": 1,
      "name": "Barcelona",
      "assets": [
        "76437aaf-5eee-4be6-9de8-2b4a4868c634"
      ],
      "description": "Campbell Scientific Regional Office"
    },
    "created_by": "cfd003d2-8d2c-4bc6-9eff-0b2ea62b5550",
    "id": "0055a718-2116-48a6-aec2-4dc16a4199bd",
    "created_ts": 1715682647131
  },
  ...
]
 	* </pre>
 	* @return the list of Station objects
 	*/
	private List<Station> readStationList() throws IOException {
		String routine = getClass().getSimpleName() + ".readStationList";
		checkTokenExpiration();
		String urlString0 = getServiceRootURI() + "organizations/" + this.organizationId + "/stations";
		urlString0 = appendStandardQueryParameters(urlString0);

		List<Station> stationList = new ArrayList<>();

		String urlStringEncoded = urlString0;
		MultiKeyStringDictionary requestProperties = new MultiKeyStringDictionary();
		requestProperties.add("Authorization", "Bearer " + this.token.getAccessToken());
		if ( this.debug ) {
			//Message.printStatus(2, routine, "Reading station list using token: " + this.token.getAccessToken());
		}
		int timeoutSeconds = 300;
		int offset = 0;
		int requestCount = 0;
		// Loop until all the data pages have been read.
		while ( true ) {
			++requestCount;
			if ( requestCount > 1 ) {
				offset += this.requestLimit;
			}
			String urlString = appendOffsetQueryParameter ( urlStringEncoded, offset );
			Message.printStatus(2, routine, "Reading station list (offset=" + offset + ", limit=" + this.requestLimit + ") : " + urlString);
			UrlReader urlReader = new UrlReader(urlString, requestProperties, null, timeoutSeconds*1000 );
			UrlResponse urlResponse = null;
			try {
				urlResponse = urlReader.read();
			}
			catch ( Exception e ) {
				Message.printWarning(3, routine, "Error reading 'stations' using \"" + urlString + "\".");
				Message.printWarning(3, routine, e);
				throw new RuntimeException(e);
			}
			if ( urlResponse.hadError() ) {
				// TODO smalers 2020-06-12 would be nice to not catch this immediately.
				throw new RuntimeException ( "Reading URL returned error (code=" + urlResponse.getResponseCode()
					+ "): " + urlResponse.getResponseError() );
			}
			else if ( urlResponse.getResponseCode() != 200 ) {
				throw new RuntimeException ( "Reading URL returned error code: " + urlResponse.getResponseCode() );
			}
			else {
				// Parse the JSON response into objects.
				ObjectMapper mapper = new ObjectMapper();
				// Not needed.
				//mapper.registerModule(new JavaTimeModule());
				String responseJson = urlResponse.getResponse();
				Message.printStatus(2, routine, "JSON response has length = " + responseJson.length());
				try {
					if ( this.debug ) {
						// The following logs JSON without formatting.
						//Message.printStatus(2, routine, "Response=" + responseJson);
						// The following logs JSON with formatting.
						ObjectMapper outputMapper = new ObjectMapper();
						String prettyJson = outputMapper.writerWithDefaultPrettyPrinter()
							.writeValueAsString(outputMapper.readTree(responseJson));
						Message.printStatus(2, routine, "Response (formatted)=" + prettyJson);
					}
					List<Station> stationList0 = mapper.readValue(responseJson, new TypeReference<List<Station>>(){});
					Message.printStatus(2, routine, "  Read " + stationList0.size() + " stations.");
					stationList.addAll(stationList0);
					if ( stationList0.size() < this.requestLimit ) {
						// Have read all the paged data.
						break;
					}
				}
				catch ( Exception e ) {
					Message.printWarning(3, routine, "Error reading 'stations' using \"" + urlString + "\".");
					Message.printWarning(3, routine, e);
					throw new RuntimeException(e);
				}
			}
		}

		// Sort on the name.
		Collections.sort(stationList, new StationComparator());

		// Clean the data.
		Station.cleanData ( stationList );

		return stationList;
	}

    /**
     * Read a single time series given its time series identifier using default read properties.
     * @param tsid time series identifier.
     * @param readStart start of read, will be set to 'periodStart' service parameter.
     * @param readEnd end of read, will be set to 'periodEnd' service parameter.
     * @return the time series or null if not read
     */
    public TS readTimeSeries ( String tsid, DateTime readStart, DateTime readEnd, boolean readData ) {
    	String routine = getClass().getSimpleName() + ".readTimeSeries";
    	try {
    		return readTimeSeries ( tsid, readStart, readEnd, readData, null );
    	}
    	catch ( Exception e ) {
    		// Throw a RuntimeException since the method interface does not include an exception type.
    		Message.printWarning(2, routine, e);
    		throw new RuntimeException ( e );
    	}
    }

    /**
     * Read a single time series given its time series identifier.
     * If the identifier is not unique based on initial information, ignore cases where the datastream status is 'inactive'.
     * @param tsidReq requested time series identifier.
     * The output time series may be different depending on the requested properties.
     * @param readStart start of read, will be set to 'periodStart' service parameter, can be in any time zone
     * @param readEnd end of read, will be set to 'periodEnd' service parameter, can be in any time zone
     * @param readProperties additional properties to control the query:
     * <ul>
     * <li> "Debug" - Boolean, if true, turn on debug for the query</li>
     * <li> "IncludeNullData" - Boolean, whether to include null data values (default is false)</li>
	 * <li> "ProgressListener" - TSProgressListener, to provide progress while reading time series</li>
     * <li> "Timeout" - Integer, timeout (Integer seconds), for web service requests</li>
     * <li> "TimePrecision" - String, time precision to use for date/times,
     *      useful when need to compare to another data source< such as database with the same data</li>
     * <li> "Timezone" - String, timezone such as "US/Eastern" to convert from CampbellON UTC to another time zone</li>
     * <li> "Units" - String, data units to assign to the time series (because CampbellON does not assign)</li>
     * </ul>
     * @return the time series or null if not read
     */
    public TS readTimeSeries (
    	String tsidReq,
    	DateTime readStart,
    	DateTime readEnd,
    	boolean readData,
    	HashMap<String,Object> readProperties
    	) throws Exception {
    	String routine = getClass().getSimpleName() + ".readTimeSeries";
		checkTokenExpiration();

    	// Get the properties of interest:
    	// - corresponds to parameters in the ReadCampbellON command
    	// - TSID command uses the defaults and may result in more exceptions because TSID can only handle general behavior
    	if ( readProperties == null ) {
    		// Create an empty hashmap if necessary to avoid checking for null below.
    		readProperties = new HashMap<>();
    	}
    	// 'Debug' - not currently used.
    	// 'IncludeNullData' - whether to include null data values
    	boolean includeNullData = false;
    	Object object = readProperties.get("IncludeNullData");
    	if ( (object != null) && (object instanceof Boolean) ) {
    		includeNullData = Boolean.valueOf((Boolean)object);
    	}
    	// 'TimePrecision'
    	// - for date/time precision
    	// - will be treated as a regular interval below
    	String TimePrecision = null;
    	TimeInterval timePrecision = null;
    	object = readProperties.get("TimePrecision");
    	if ( (object != null) && (object instanceof String) ) {
    		TimePrecision = (String)object;
    		timePrecision = TimeInterval.parseInterval(TimePrecision);
    	}
    	// 'ProgressListener' - not currently used
    	TSProgressListener tsProgressListener = null;
    	object = readProperties.get("ProgressListener");
    	if ( (object != null) && (object instanceof TSProgressListener) ) {
    		tsProgressListener = (TSProgressListener)object;
    	}
    	// 'Timeout':
    	// - allow the timeout to be set
    	object = readProperties.get("Timeout");
    	Integer timeoutSeconds = null;
    	if ( (object != null) && (object instanceof Integer) ) {
    		timeoutSeconds = (Integer)object;
    	}
    	// 'Timezone':
    	// - default output time zone is UTC
    	// - will be overridden below if provided
    	ZoneId outputZoneId = ZoneId.of("UTC");
    	String timezone = outputZoneId.toString();
    	object = readProperties.get("Timezone");
    	if ( (object != null) && (object instanceof String) ) {
    		// Have a time zone to use for output.
    		timezone = (String)object;
    		outputZoneId = ZoneId.of(timezone);
    	}
    	Message.printStatus(2, routine, "Output timezone=\"" + timezone + "\", time precision=" + timePrecision + ".");
    	if ( timezone.equals("UTC") ) {
    		Message.printStatus(2, routine, "  CampbellON UTC data will be output without converting the time zone.");
    	}
    	else {
    		Message.printStatus(2, routine, "  CampbellON UTC data will be converted to \"" + timezone + "\".");
    	}
    	// 'Units':
    	// - to set in the time series because CampbellON does not provide
    	String units = null;
    	object = readProperties.get("Units");
    	if ( (object != null) && (object instanceof String) ) {
    		units = (String)object;
    	}

		// Determine the period to read:
		// - 'readStartRequested' = as requested, defaulting to computer time zone if necessary
		// - 'readEndRequested' = as requested, defaulting to computer time zone if necessary
    	Message.printStatus(2, routine, "Reading requested period readStart=" + readStart + " to readEnd=" + readEnd);
		DateTime readStartRequested = determineReadStartRequested ( readStart );
		if ( timePrecision != null ) {
			readStartRequested.setPrecision(timePrecision.getBase());
		}
		DateTime readStartUTC = determineReadStartUTC ( readStartRequested );

		DateTime readEndRequested = determineReadEndRequested ( readEnd );
		if ( timePrecision != null ) {
			readEndRequested.setPrecision(timePrecision.getBase());
		}
		DateTime readEndUTC = determineReadEndUTC ( readEndRequested );

    	TS ts = null;

    	// Create a time series identifier for the requested TSID:
    	// - the actual output may be set to a different identifier based on the above properties
    	// - also save interval base and multiplier for the original request
    	TSIdent tsidentReq = TSIdent.parseIdentifier(tsidReq);

    	// Time series catalog for the single matching time series.
 		TimeSeriesCatalog tscatalog = null;

   		// Use CampbellON time series identifier parts to match a time series in the catalog:
   		// - station_no.stationparamer_no-ts_shortname
   		// - if necessary: station_no.'stationparameter_no'-'ts_shortname'
 		// - if more than one are matched, ignore if datastream status is 'inactive'
   		List<TimeSeriesCatalog> tscatalogReqList = TimeSeriesCatalog.findForTSIdent ( this.tscatalogList, tsidentReq );
   		if ( tscatalogReqList.size() == 0 ) {
   			// Did not match any time series.
   			throw new RuntimeException ( "No time series catalog found matching TSID = \"" + tsidentReq + "\" in " + this.tscatalogList.size() + " tscatalog.");
   		}
   		else if ( tscatalogReqList.size() > 1 ) {
   			// Matched more than one time series so identifier information is not unique:
   			// - this can occur, for example, if an Aspen 10 asset was replaced and the old and new are in the database
   			// - delete any where datastream status is 'inactive'
   			for ( int icatalog = tscatalogReqList.size() - 1; icatalog >= 0; icatalog-- ) {
   				TimeSeriesCatalog tscatalog2 = tscatalogReqList.get(icatalog);
   				String datastreamStatus = tscatalog2.getDatastreamStatus();
   				if ( (datastreamStatus != null) && ! datastreamStatus.isEmpty() && datastreamStatus.equalsIgnoreCase("inactive") ) {
   					// The datastream is inactive so remove from the list.
   					tscatalogReqList.remove(icatalog);
   				}
   			}
   		}
   		// Check the size again after possible adjustments.
   		if ( tscatalogReqList.size() > 1 ) {
   			// Matched more than one time series so identifier information is not unique.
   			boolean dev = false;
   			if ( dev ) {
   				// For now use the first one.
   				Message.printStatus ( 2, routine, "Matched " + tscatalogReqList.size() + " time series catalog for TSID = " + tsidentReq + ", using the first.");
   				tscatalog = tscatalogReqList.get(0);
   			}
   			else {
   				// Production:
   				// - this should not happen and may require defining a new statio and re-adding the asset
   				throw new RuntimeException ( "Matched " + tscatalogReqList.size() + " time series catalog for TSID = " + tsidentReq + ", expecting 1.");
   			}
   		}
   		else {
   			// Matched a single time series so can continue:
   			// - ts_id is used below to read data
   			Message.printStatus(2, routine, "Matched a single time series catalog for TSID = \"" + tsidReq + "\"." );
   			tscatalog = tscatalogReqList.get(0);
   		}

    	// Create the time series and set properties:
    	// - above code used "req" (requested) variables based on the requested TSID

    	ts = TSUtil.newTimeSeries(tsidReq, true);

    	// Set the time series properties.
    	try {
    		ts.setIdentifier(tsidReq);
    	}
    	catch ( Exception e ) {
    		throw new RuntimeException ( e );
    	}
    	// Set the period to bounding data records.
    	if ( readStartUTC != null ) {
    		ts.setDate1Original(readStartUTC);
    		ts.setDate1(readStartUTC);
    	}
    	if ( readEndUTC != null ) {
    		ts.setDate2Original(readEndUTC);
    		ts.setDate2(readEndUTC);
    	}

    	// Set standard properties:
    	// - use station name and datastream field for the description because datastream does not have a name or description
		ts.setDescription(tscatalog.getStationName() + " - " + tscatalog.getDatastreamField());
		if ( (units != null) && !units.isEmpty() ) {
			// Units were provided so use them.
			ts.setDataUnits(units);
			ts.setDataUnitsOriginal(units);
		}
		else {
			// Default is no units because cannot be determined from CampbellON.
			ts.setDataUnits("");
			ts.setDataUnitsOriginal("");
		}
		ts.setMissing(Double.NaN);

		// Set the time series properties:
		// - additional properties are set below to help understand adjusted timestamps and offset days
		setTimeSeriesProperties ( ts, tscatalog );

    	if ( readData ) {
    		// Update the progress listener.
   			if ( tsProgressListener != null ) {
   				// Initialize the progress listener:
   				// - everything will be done with percentage
   				tsProgressListener.timeSeriesProgress(0, 100, -1.0F, "Requesting the time series.");
   			}

    		// Also read the time series values:
   			// - it is possible that the request could hit the maximum limit, in which case it needs to be called multiple times
    		String datastreamId = tscatalog.getDatastreamId();
   			List<DatastreamDatapointData> dataList = new ArrayList<>();
   			int offset = 0;
   			int requestCount = 0;
   			// Loop until all the data pages have been read:
   			// - TODO smalers 2026-12-28 it is unclear whether the limit applies to the "datapoints" parent or the data list in the object
   			// - the documentation example shows limit of 1 and offset of 0, which does not make sense
   			//      https://campbellon.com/docs/#tag/datastreams-v1/GET/api/v1/organizations/{organizationId}/datastreams/{datastreamId}/datapoints
   			while ( true ) {
   				++requestCount;
   				if ( requestCount > 1 ) {
   					offset += this.requestLimitForDatastreamDatapoint;
   				}
    			DatastreamDatapoint datastreamDatapoint = readDatastreamDatapoint ( datastreamId, readStartUTC, readEndUTC, timeoutSeconds, offset );

    			// The data are ordered with oldest first:
    			// - the 'dataList' may be null, for example when the CampbellON system is offline
    			List<DatastreamDatapointData> dataList0 = datastreamDatapoint.getData();
				dataList.addAll(dataList0);
				if ( dataList0.size() < this.requestLimitForDatastreamDatapoint ) {
					// Have read all the paged data.
					break;
				}
    		}

			if ( tsProgressListener != null ) {
				// Set the progress:
				// - 50% since request is complete
				tsProgressListener.timeSeriesProgress(50, 100, -1.0F, "Time series request returned from web services.");
			}
    		if ( (dataList != null) && (dataList.size() > 0) ) {
    			// Set the period based on data from the first and last values:
    			// - this values may be adjusted below
    			Message.printStatus(2, routine, "Read " + dataList.size() + " data points for datastream \""
    				+ datastreamId + "\" for readStartUTC=" + readStartUTC + " to readEndUTC=" + readEndUTC );
    			DateTime readStartOutput = dataList.get(0).getTimestampAsDateTime(outputZoneId);
    			if ( timePrecision != null ) {
		  			readStartOutput.setPrecision(timePrecision.getBase());
	  			}
    			ts.setDate1(readStartOutput);
    			ts.setDate1Original(ts.getDate1());
    			DateTime readEndOutput = dataList.get(dataList.size() - 1).getTimestampAsDateTime(outputZoneId);
    			if ( timePrecision != null ) {
		  			readEndOutput.setPrecision(timePrecision.getBase());
	  			}
    			ts.setDate2(readEndOutput);
    			ts.setDate2Original(ts.getDate2());

    			// Allocate the time series data array:
    			// - do this after adjusting the period for timestamps
    			// - irregular interval does not allocate an array up front
    			ts.allocateDataSpace();

    			// Loop through the data values and set the data.
    			for ( DatastreamDatapointData data : dataList ) {
    				DateTime dt = data.getTimestampAsDateTime ( outputZoneId );
    				Double value = data.getValue();
   					// Handle nulls:
    				// - Nulls may occur if the API changes?
    				// - have seen some null values (don't include unless indicated)
    				if ( dt != null ) {
    					if ( (value != null) || ((value == null) && includeNullData) ) {
    						if ( timePrecision != null ) {
    							// Set the time precision to the requested.
		  						dt.setPrecision(timePrecision.getBase());
    						}
    						ts.setDataValue(dt, data.getValue());
    					}
    				}
	  			}

				if ( tsProgressListener != null ) {
					// Set the progress:
					// - 100% since complete
					tsProgressListener.timeSeriesProgress(100, 100, -1.0F, "Time series has been read.");
				}
    		}
    		else {
    			Message.printStatus(2, routine, "No datapoints read for datastream \""
    				+ datastreamId + "\" for readStartUTC=" + readStartUTC + " to readEndUTC=" + readEndUTC );
    		}

    	}

    	return ts;
    }

	/**
	 * Read time series catalog, which uses the cached datastreams and other data.
	 * @param dataTypeReq Requested data type (e.g., "DischargeRiver") or "*" to read all data types,
	 *        or null to use default of "*".
	 * @param dataIntervalReq Requested data interval (e.g., "IrregSecond") or "*" to read all intervals,
	 *        or null to use default of "*".
	 * @param ifp input filter panel with "where" conditions
	 */
	public List<TimeSeriesCatalog> readTimeSeriesCatalog ( String dataTypeReq, String dataIntervalReq, InputFilter_JPanel ifp ) {
		String routine = getClass().getSimpleName() + ".readTimeSeriesCatalog";

		// Loop through the datastreams and add an entry in the catalog.
		List<TimeSeriesCatalog> tscatalogList = new ArrayList<>();
		for ( Datastream datastream : this.datastreamList ) {
			if ( (dataTypeReq != null) && !dataTypeReq.isEmpty() && !dataTypeReq.equals("*") ) {
				// Filter based on the data type.
				if ( !datastream.getMetadata().getField().equals(dataTypeReq) ) {
					// Data type did not match.
					continue;
				}
			}

			if ( (dataIntervalReq != null) && !dataIntervalReq.isEmpty() && !dataIntervalReq.equals("*") ) {
				// Filter based on the data interval:
				// - currently all are IrregSecond so no filter
			}

			/*
			// Add query parameters based on the input filter:
			// - this includes list type parameters and specific parameters to match database values
			int numFilterWheres = 0; // Number of filter where clauses that are added.
			if ( ifp != null ) {
	        	int nfg = ifp.getNumFilterGroups ();
	        	InputFilter filter;
	        	for ( int ifg = 0; ifg < nfg; ifg++ ) {
	            	filter = ifp.getInputFilter ( ifg );
	            	//Message.printStatus(2, routine, "IFP whereLabel =\"" + whereLabel + "\"");
	            	boolean special = false; // TODO smalers 2022-12-26 might add special filters.
	            	if ( special ) {
	            	}
	            	else {
	            		// Add the query parameter to the URL.
				    	filter = ifp.getInputFilter(ifg);
				    	String queryClause = WebUtil.getQueryClauseFromInputFilter(filter,ifp.getOperator(ifg));
				    	if ( Message.isDebugOn ) {
				    		Message.printStatus(2,routine,"Filter group " + ifg + " where is: \"" + queryClause + "\"");
				    }
				    	if ( queryClause != null ) {
				    	requestUrl.append("&" + queryClause);
				    		++numFilterWheres;
				    	}
	            	}
	        	}
			}
			*/

			TimeSeriesCatalog tscatalog = new TimeSeriesCatalog();

			// Standard properties expected by TSTool:
			// - datatype - set below from datastream metadata
			// - interval is always IrregSecond pending other information
			// - not sure how to get the units
			tscatalog.setDataInterval("IrregSecond");
			tscatalog.setDataUnits("");

			// Set datastream data.
			tscatalog.setDatastreamId(datastream.getId());
			DatastreamMetadata datastreamMetadata = datastream.getMetadata();
			Message.printStatus(2, routine,
				"Adding tscatalog for datastream ID \"" + datastream.getId() + "\" field=\"" + datastreamMetadata.getField() + "\".");
			if ( datastreamMetadata != null ) {
				tscatalog.setDataType(datastreamMetadata.getField());
				tscatalog.setDatastreamAlias(datastreamMetadata.getAlias());
				tscatalog.setDatastreamField(datastreamMetadata.getField());
				tscatalog.setDatastreamStatus(datastreamMetadata.getStatus());
				tscatalog.setDatastreamTable(datastreamMetadata.getTable());
			}

			// Set station data.
			tscatalog.setStationId ( datastream.getStationId() );
			// Have enough data to set the time series identifier:
			// - this should be the same as the table model getTimeSeriesIdentifierFromTableModel method,
			//   but the table model is not active here
			tscatalog.setTSID(tscatalog.getStationId() + "." + TS_DATA_SOURCE + "." + tscatalog.getDataType() + "." + tscatalog.getDataInterval());
			Station station = Station.findStationForStationId ( this.stationList, datastream.getStationId() );
			StationMetadata stationMetadata = null;
			if ( station != null ) {
				// Set station metadata in the tscatalog.
				stationMetadata = station.getMetadata();
				Message.printStatus(2, routine, "  Found station ID=\"" + station.getId() + "\" name=\"" + stationMetadata.getName()
					+ "\" for datastream ID \"" + datastream.getId() + "\".");
				if ( stationMetadata != null ) {
					Message.printStatus(2, routine, "  Found station metadata.");
					tscatalog.setStationName(stationMetadata.getName());
					tscatalog.setStationDescription(stationMetadata.getDescription());
					Location location = stationMetadata.getLocation();
					if ( location != null ) {
					    Message.printStatus(2, routine, "  Found station metadata location.");
						tscatalog.setStationLatitude(location.getLatitude());
						tscatalog.setStationLongitude(location.getLongitude());
						tscatalog.setStationElevation(location.getElevation());
					}
					else {
						Message.printStatus(2, routine, "  Station metadata location is null.");
					}
					// Set station assets in the station catalog:
					// - the metadata assets are the asset identifiers.
					List<String> assets = stationMetadata.getAssets();
					if ( (assets != null) && !assets.isEmpty() ) {
						Message.printStatus(2, routine, "  Station metadata assets (" + assets.size() + ") are available.");
						// Only use the first found asset:
						// - seems to be one asset per station
						for ( String assetId : assets ) {
							Asset asset = Asset.findAssetForAssetId ( this.assetList, assetId );
							Message.printStatus(2, routine, "  Found station metadata asset.");
							if ( asset != null ) {
								// Add asset information and then break out of the loop.
								tscatalog.setAssetId(assetId);
								AssetMetadata assetMetadata = asset.getMetadata();
								if ( assetMetadata != null ) {
									tscatalog.setAssetManufacturer(assetMetadata.getManufacturer());
									tscatalog.setAssetModel(assetMetadata.getModel());
									tscatalog.setAssetName(assetMetadata.getName());
									tscatalog.setAssetDescription(assetMetadata.getDescription());
									tscatalog.setAssetStatus(assetMetadata.getStatus());
									tscatalog.setAssetMaintMode(assetMetadata.getMaintMode());
								}
								break;
							}
							else {
								Message.printStatus(2, routine, "  Station metadata asset is null for assetId \"" + assetId + "\".");
							}
						}
					}
					else {
						Message.printStatus(2, routine, "  Station metadata assets are not available.");
					}
				}
				else {
					// Eclipse apparently deduces that the metadata will never be null but keep this code for now.
					Message.printStatus(2, routine, "  Station metadata is null.");
				}
			}
			else {
				// Station (and station metadata) is null.
				Message.printStatus(2, routine, "  Did not find station ID=\"" + datastream.getStationId() +
					"\" for datastream ID=\"" + datastream.getId() + "\".");
			}

			Asset asset = Asset.findAssetForAssetId ( this.assetList, datastream.getAssetId() );
			if ( asset != null ) {
				//tscatalog.setStationParameterLongName(timeSeries.getStationParameterLongName());
				//tscatalog.setStationParameterName(timeSeries.getStationParameterName());
				//tscatalog.setStationParameterNo(timeSeries.getStationParameterNo());
			}

			// Save the catalog in the list.
			tscatalogList.add(tscatalog);
		}

		// Check the catalog list for problems:
		// - loop backwards so that time series can be removed and not have a concurrance issue
		for ( int icatalog = tscatalogList.size() - 1; icatalog >= 0; --icatalog ) {
			TimeSeriesCatalog tscatalog = tscatalogList.get(icatalog);
			// Ignore all time series where the datastream status is inactive.
			if ( (tscatalog.getDatastreamStatus() != null) && tscatalog.getDatastreamStatus().equalsIgnoreCase("inactive") ) {
				Message.printStatus(2,routine,"Removing tscatalog with inactive datastream: " + tscatalog.getTSID());
				tscatalogList.remove(icatalog);
				continue;
			}
			// Make sure that the time series identifier is unique.
			boolean duplicateTsid = false;
			for ( TimeSeriesCatalog tscatalog2 : tscatalogList ) {
				if ( tscatalog == tscatalog2 ) {
					// Don't compare with itself.
					continue;
				}
				if ( tscatalog.getTSID().equals(tscatalog2.getTSID()) ) {
					// The time series identifier is not unique.
					duplicateTsid = true;
					break;
				}
			}
			if ( duplicateTsid ) {
				// Duplicate TSID was detected:
				// - if one or both of the datastream 
				tscatalog.addProblem("TSID is not unique.");
			}
			
			Datastream datastream = Datastream.findDatastreamForDatastreamId ( this.datastreamList, tscatalog.getDatastreamId() );
			if ( datastream != null ) {
				// Check for more than one asset ID assigned to the datastream:
				// - this only impacts metadata
				// - software does not know how to handle
				List<String> assetIdList = datastream.getMetadata().getAssetIdList();
				if ( (assetIdList == null) || (assetIdList.size() == 0) ) {
					tscatalog.addProblem("Datastream asset ID list is empty.");
				}
				else if ( assetIdList.size() > 1 ) {
					// Not a problem.
					//tscatalog.addProblem("Datastream is assigned to more than one asset.");
				}

				// Check for more than one station ID assigned to the datastream:
				// - this impacts the TSID because the station ID is used for the location ID
				// - software does not know how to handle
				List<String> stationIdList = datastream.getMetadata().getStationIdList();
				if ( (stationIdList == null) || (stationIdList.size() == 0) ) {
					tscatalog.addProblem("Datastream station ID list is empty.");
				}
				else if ( stationIdList.size() > 1 ) {
					tscatalog.addProblem("Datastream is assigned to more than one station.");
				}
			}
			
		}

		return tscatalogList;
	}

    /**
     * Read time series metadata, which results in a query that joins station, station_type, point, point_class, and point_type.
     */
    List<TimeSeriesCatalog> readTimeSeriesMeta ( String dataTypeReq, String dataIntervalReq, InputFilter_JPanel ifp ) {
    	// Remove note from data type.
	   	int pos = dataTypeReq.indexOf(" - ");
	   	if ( pos > 0 ) {
		   	dataTypeReq = dataTypeReq.substring(0, pos);
	   	}
	   	pos = dataIntervalReq.indexOf(" - ");
	   	if ( pos > 0 ) {
		   	dataIntervalReq = dataIntervalReq.substring(0, pos).trim();
	   	}
	   	// By default all time series are included in the catalog:
	   	// - the filter panel options can be used to constrain
	    return readTimeSeriesCatalog ( dataTypeReq, dataIntervalReq, ifp );
	}

	/**
 	* Read the variable list objects from the "/variables" service.
 	* The JSON looks like the following:
 	* <pre>
 	*
[
  {
    "metadata": {
      "location": {
        "elevation": 121,
        "longitude": 2.159059712412,
        "latitude": 41.414280730711
      },
      "$profile": "station",
      "$version": 1,
      "name": "Barcelona",
      "assets": [
        "76437aaf-5eee-4be6-9de8-2b4a4868c634"
      ],
      "description": "Campbell Scientific Regional Office"
    },
    "created_by": "cfd003d2-8d2c-4bc6-9eff-0b2ea62b5550",
    "id": "0055a718-2116-48a6-aec2-4dc16a4199bd",
    "created_ts": 1715682647131
  },
  ...
]
 	* </pre>
 	* @return the list of Variable objects
 	*/
	private List<Variable> readVariableList() throws IOException {
		String routine = getClass().getSimpleName() + ".readVariableList";
		checkTokenExpiration();
		String urlString0 = getServiceRootURI() + "organizations/" + this.organizationId + "/variables";
		urlString0 = appendStandardQueryParameters(urlString0);

		List<Variable> variableList = new ArrayList<>();

		String urlStringEncoded = urlString0;
		MultiKeyStringDictionary requestProperties = new MultiKeyStringDictionary();
		requestProperties.add("Authorization", "Bearer " + this.token.getAccessToken());
		if ( this.debug ) {
			//Message.printStatus(2, routine, "Reading variable list using token: " + this.token.getAccessToken());
		}
		int timeoutSeconds = 300;
		int offset = 0;
		int requestCount = 0;
		// Loop until all the data pages have been read.
		while ( true ) {
			++requestCount;
			if ( requestCount > 1 ) {
				offset += this.requestLimit;
			}
			String urlString = appendOffsetQueryParameter ( urlStringEncoded, offset );
			Message.printStatus(2, routine, "Reading variable list (offset=" + offset + ", limit=" + this.requestLimit + ") : " + urlString);
			UrlReader urlReader = new UrlReader(urlString, requestProperties, null, timeoutSeconds*1000 );
			UrlResponse urlResponse = null;
			try {
				urlResponse = urlReader.read();
			}
			catch ( Exception e ) {
				Message.printWarning(3, routine, "Error reading 'variables' using \"" + urlString + "\".");
				Message.printWarning(3, routine, e);
				throw new RuntimeException(e);
			}
			if ( urlResponse.hadError() ) {
				// TODO smalers 2020-06-12 would be nice to not catch this immediately.
				throw new RuntimeException ( "Reading URL returned error (code=" + urlResponse.getResponseCode()
					+ "): " + urlResponse.getResponseError() );
			}
			else if ( urlResponse.getResponseCode() != 200 ) {
				throw new RuntimeException ( "Reading URL returned error code: " + urlResponse.getResponseCode() );
			}
			else {
				// Parse the JSON response into objects.
				ObjectMapper mapper = new ObjectMapper();
				// Not needed.
				//mapper.registerModule(new JavaTimeModule());
				String responseJson = urlResponse.getResponse();
				Message.printStatus(2, routine, "JSON response has length = " + responseJson.length());
				try {
					if ( this.debug ) {
						// The following logs JSON without formatting.
						//Message.printStatus(2, routine, "Response=" + responseJson);
						// The following logs JSON with formatting.
						ObjectMapper outputMapper = new ObjectMapper();
						String prettyJson = outputMapper.writerWithDefaultPrettyPrinter()
							.writeValueAsString(outputMapper.readTree(responseJson));
						Message.printStatus(2, routine, "Response (formatted)=" + prettyJson);
					}
					List<Variable> variableList0 = mapper.readValue(responseJson, new TypeReference<List<Variable>>(){});
					Message.printStatus(2, routine, "  Read " + variableList0.size() + " datastreams.");
					variableList.addAll(variableList0);
					if ( variableList0.size() < this.requestLimit ) {
						// Have read all the paged data.
						break;
					}
				}
				catch ( Exception e ) {
					Message.printWarning(3, routine, "Error reading 'variables' using \"" + urlString + "\".");
					Message.printWarning(3, routine, e);
					throw new RuntimeException(e);
				}
			}
		}

		// Sort on the name.
		//Collections.sort(variableList, new VariableComparator());
		return variableList;
	}

    /**
     * Read the version from the web service, used when processing #@require commands in TSTool.
     * TODO smalers 2023-01-03 need to figure out if a version is available.
     */
    private String readVersion () {
		checkTokenExpiration();
    	return "";
    }

    /**
     * Set the time series properties from the TimeSeriesCatalog.
     * @param ts the time series to update
     * @param tscatalog the time series catalog matching the time series
     */
    private void setTimeSeriesProperties ( TS ts, TimeSeriesCatalog tscatalog ) {
    	// Set all the CampbellON properties that are known for the time series:
    	// - use names that match the CampbellON API to allow using the API documentation

    	ts.setProperty("station.description", tscatalog.getStationDescription());
    	ts.setProperty("station.elevation", tscatalog.getStationElevation());
    	ts.setProperty("station.id", tscatalog.getStationId());
    	ts.setProperty("station.latitude", tscatalog.getStationLatitude());
    	ts.setProperty("station.longitude", tscatalog.getStationLongitude());
    	ts.setProperty("station.name", tscatalog.getStationName());

    	ts.setProperty("asset.description", tscatalog.getAssetDescription());
    	ts.setProperty("asset.id", tscatalog.getAssetId());
    	ts.setProperty("asset.manufacturer", tscatalog.getAssetManufacturer());
    	ts.setProperty("asset.model", tscatalog.getAssetModel());
    	ts.setProperty("asset.name", tscatalog.getAssetName());
    	ts.setProperty("asset.status", tscatalog.getAssetStatus());
    	ts.setProperty("asset.maint_mode", tscatalog.getAssetMaintMode());

    	ts.setProperty("datastream.alias", tscatalog.getDatastreamAlias());
    	ts.setProperty("datastream.field", tscatalog.getDatastreamField());
    	ts.setProperty("datastream.id", tscatalog.getDatastreamId());
    	ts.setProperty("datastream.status", tscatalog.getDatastreamStatus());
    }

}
