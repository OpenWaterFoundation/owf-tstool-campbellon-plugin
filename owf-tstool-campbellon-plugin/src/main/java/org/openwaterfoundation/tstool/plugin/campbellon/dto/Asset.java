// Asset - results from assets service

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

package org.openwaterfoundation.tstool.plugin.campbellon.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * CampbellON API "assets" object.
 * <pre>

 B - values are in both Campbell Cloud and CampbellOn
 O - values are in CampbellOn only
 C - values are in Campbell Cloud only
 
 CampbellOn:
 
[
  {
    "relationships": {
      "outgoing": [
        {
          "relationship_type": "CHILD_OF",
          "target_entity_id": "01a155f6-9e18-7b13-bdb0-11d9297846a6",
          "target_entity_profile": "DATASTREAM",
          "metadata": {}
        },
        ...
        {
          "relationship_type": "PARENT_OF",
          "target_entity_id": "724c822c-ce9e-4340-b675-7851d77873b6",
          "target_entity_profile": "STATION",
          "metadata": {
            "name": "Fairview Mountain Church"
          }
        },
        ... many ...
      ]
    },
B   "id": "01a1318b-8998-783a-abda-bd42b4b89d28",
O   "profile": "ASSET",
B   "created_by": "682d3ac8-45ad-4d4c-b154-b3803e3c26a8",
B   "updated_by": "00000000-0000-0000-0000-000000000001",
O   "last_platform_event_id": "02f1a05f-72a4-4901-b49e-746252bf129d",
B   "metadata": {
      "$profile": "aspen10",
      "$version": 1,
      "auto_update": {
        "os": true,
        "os_version": "",
        "recipe": true,
        "recipe_version": ""
      },
      "configuration": {
        "communication_threshold": 60,
        "connection_type": "MQTT",
        "timezone": "Etc/UTC"
      },
      "description": "RainVUE station",
      "labels": [],
      "maint_mode": false,
      "manufacturer": "Campbell Scientific",
      "model": "aspen10",
      "name": "Fairview Church",
      "serial": "9Z6W-CLEQ-KKA4",
      "state": {
        "BattType": "PN35360_PHD26650_35L_1S2P_7200",
        "CellICCID": "89148000008283738585",
        "CellIMEI": "863859042682877",
        "CellMSISDN": "+13852894005",
        "CellVersion": "BG95M2LAR02A04_01.007.01.007",
        "CompileResults": "CPU:recipe.crb -- Compiled OK.\r\n",
        "GNSSAlt": 381.7,
        "GNSSFix": "3D Fix",
        "GNSSLat": 41.14484,
        "GNSSLon": -76.69212,
        "Model": "ASPEN10-CELL",
        "OSDate": "11/18/2025",
        "OSSignature": 23360,
        "OSVersion": "ASPEN10.1.6.0",
        "ProgSignature": 50864,
        "ProgState": "Running",
        "RecipeID": "019ffd73-df1d-7beb-9fd3-936ec073c93a",
        "RecipeName": "RainVUE10 (in) Recipe",
        "RecipeVer": "01a1848c-3cd8-785c-a7d3-e2acb97a0a6c",
        "RevBoard": "0.00",
        "RunSignature": 29922,
        "Sensor": "014CampbellRainVU10iSN=250737",
        "SensorAddr": "0",
        "SensorVersion": "",
        "SerialNumber": "1075498959",
        "StartTime": "2026-12-08T17:04:04.000127",
        "Version": "1.6.0"
      },
      "status": "active",
      "uid": "9Z6W-CLEQ-KKA4"
    },
B   "created_ts": 1791832590861,
B   "updated_ts": 1797276895481
  },

 Previous Campbell Cloud:
[
  {
B   "id": "ef8d612a-796c-4a61-94ff-fdf76dc96ff1",
B   "created_by": "53c59382-87e7-4bdc-9323-5aafddeca743",
B   "updated_by": "00000000-0000-4000-0000-000000000002",
B   "metadata": {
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
B   "updated_ts": 1758145740358,
B   "created_ts": 1756916477809
  }
]
 * </pre>
 */
@JsonIgnoreProperties(ignoreUnknown=true)
public class Asset {
	/**
	 * "id"
	 */
	@JsonProperty("id")
	private String id = "";

	/**
	 * "profile" - available in CampbellON
	 */
	@JsonProperty("profile")
	private String profile = "";

	/**
	 * "created_by"
	 */
	@JsonProperty("created_by")
	private String createdBy = "";

	/**
	 * "updated_by"
	 */
	@JsonProperty("updated_by")
	private String updated_by = "";

	/**
	 * "metadata".
	 */
	private AssetMetadata metadata = null;

	/**
	 * "created_ts"
	 */
	@JsonProperty("created_ts")
	private Long createdTimestamp = null;

	/**
	 * "updated_ts"
	 */
	@JsonProperty("updated_ts")
	private Long updatedTimestamp = null;

	/**
	 * Default constructor used by Jackson.
	 */
	public Asset () {
	}

	/**
	 * Clean the data, for example by replacing curly single quote with straight single quote.
	 * This is helpful when an output format cannot handle such data values.
	 */
	public void cleanData () {
		if ( this.metadata != null ) {
			this.metadata.cleanData();
		}
	}

	/**
	 * Clean the data, for example by replacing curly single quote with straight single quote.
	 * This is helpful when an output format cannot handle such data values.
	 * @param stations list of stations to clean
	 */
	public static void cleanData ( List<Asset> assets ) {
		if ( assets != null ) {
			for ( Asset asset : assets ) {
				asset.cleanData ();
			}
		}
	}

	/**
	 * Find an asset given the assetId.
	 * @param assets the list of assets to search
	 * @param assetId asset identifier to match.
	 * @return an asset that matches the requested asset ID, or null if not found
	 */
	public static Asset findAssetForAssetId ( List<Asset> assets, String assetId ) {
		Asset foundAsset = null;
		if ( assetId == null ) {
			return null;
		}
		if ( assets != null ) {
			for ( Asset asset : assets ) {
				if ( asset.getId().equals(assetId) ) {
					foundAsset = asset;
					break;
				}
			}
		}
		return foundAsset;
	}

	/**
	 * Return the station "created_by".
	 * @return the station "created_by".
	 */
	public String getCreatedBy () {
		return this.createdBy;
	}

	/**
	 * Return the station "created_ts".
	 * @return the station "created_ts".
	 */
	public Long getCreatedTimestamp () {
		return this.createdTimestamp;
	}

	/**
	 * Return the station identifier.
	 * @return the station identifier.
	 */
	public String getId () {
		return this.id;
	}

	/**
	 * Return the station metadata.
	 * @return the station metadata.
	 */
	public AssetMetadata getMetadata () {
		return this.metadata;
	}

	/**
	 * Return the profile.
	 * @return the profile
	 */
	public String getProfile () {
		return this.profile;
	}

	/**
	 * Return the station "updated_ts".
	 * @return the station "updated_ts".
	 */
	public Long getUpdatedTimestamp () {
		return this.updatedTimestamp;
	}

}
