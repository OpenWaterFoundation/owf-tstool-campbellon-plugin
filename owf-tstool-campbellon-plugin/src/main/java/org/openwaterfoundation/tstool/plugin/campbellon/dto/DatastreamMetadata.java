// DatastreamMetadata - results from list-datastreams service, "metadata" object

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
 * CampbellON API "list-datastreams" "metadata" object.
<pre>

 B - values are in both Campbell Cloud and CampbellOn
 O - values are in CampbellOn only
 C - values are in Campbell Cloud only

CampbellOn:

  {
    "updated_by": "0fbc0696-df4a-4def-b656-07f266a0a6bc",
    "updated_ts": 1764706982944,
    "id": "019a4ab5-bba4-79d5-81cf-04eb7d52b9fd",
    "created_by": "00000000-0000-0000-0000-000000000002",
===="metadata": {
 B    "$profile": "datastream",
      "$relationships": {
        "asset_id": {
          "profile": "ASSET",
          "type": "PARENT_OF"
        },
        "station_id": {
          "profile": "STATION",
          "type": "PARENT_OF"
        }
      },
 B    "$version": 1,
 B    "alias": "recordrainvue10in",
 b    "asset_id": [                                       Previously not in metadata and a simple string.
        "e284ba8f-02ce-438c-8d83-4170ef910cbb"
      ],
 B    "field": "record",
 b    "station_id": [                                     Previously not in metadata and a simple string.
        "7130b1c3-8ed9-480c-9714-935ccfbe9ae1"
      ],
 B    "status": "active",
 B    "table": "RainVUE10in"
====},
    "created_ts": 1762190015396
  },

Old Campbell Cloud:

  {
 b  "station_id": "1bfdaf3d-f921-4fcd-88bf-33e8dabd5be2",
    "created_ts": 1695669740067,
    "created_by": "b7f5814f-df9d-43e2-b790-a6209cd84bb8",
===="metadata": {
 B    "status": "active",
      "aggregate_func": null,
 B    "table": "ClimaVUE50",
 B    "alias": "record@climavue50",
 B    "$version": 1,
 B    "$profile": "datastream",
 B    "field": "record"
====},
 b  "asset_id": "e4256734-c1a3-43b9-a7a1-62f040fd59d6",
    "organization_id": "867e3a14-7614-47a2-a5fa-73e831cfc170",
    "id": "018acdca-e223-7405-a060-b23851d878b3"
  },
</pre>
 */
@JsonIgnoreProperties(ignoreUnknown=true)
public class DatastreamMetadata {
	// List in the order of the example above.
	/**
	 * "status"
	 */
	@JsonProperty("status")
	private String status = "";

	/**
	 * "aggregate_func"
	 */
	@JsonProperty("aggregate_func")
	private String aggregateFunc = "";

	/**
	 * "asset_id"
	 */
	@JsonProperty("asset_id")
	private List<String> assetIdList = null;

	/**
	 * "station_id"
	 */
	@JsonProperty("station_id")
	private List<String> stationIdList = null;

	/**
	 * "table"
	 */
	@JsonProperty("table")
	private String table = "";

	/**
	 * "alias"
	 */
	@JsonProperty("alias")
	private String alias = "";
	
	/**
	 * "$version"
	 */
	@JsonProperty("$version")
	private Integer version = null;

	/**
	 * "$profile"
	 */
	@JsonProperty("$profile")
	private String profile = "";

	/**
	 * "field"
	 */
	@JsonProperty("field")
	private String field = "";

	/**
	 * Default constructor used by Jackson.
	 */
	public DatastreamMetadata () {
	}

	/**
	 * Return the datastream metadata alias.
	 * @return the datastream metadata alias. 
	 */
	public String getAlias () {
		return this.alias;
	}

	/**
	 * Return the asset ID, or null if no single ID is available.
	 * @return the asset ID
	 */
	public String getAssetId () {
		if ( this.assetIdList == null ) {
			return null;
		}
		else if ( this.assetIdList.size() == 1 ) {
			return this.assetIdList.get(0);
		}
		else {
			// For now return null.
			// May need to implement a specific exception.
			return null;
		}
	}

	/**
	 * Return the datastream metadata asset ID list.
	 * @return the datastream metadata asset ID list. 
	 */
	public List<String> getAssetIdList () {
		return this.assetIdList;
	}

	/**
	 * Return the datastream metadata field.
	 * @return the datastream metadata field. 
	 */
	public String getField () {
		return this.field;
	}

	/**
	 * Return the datastream metadata profile.
	 * @return the datastream metadata profile. 
	 */
	public String getProfile () {
		return this.profile;
	}

	/**
	 * Return the station ID, or null if no single station ID is available.
	 * @return the station ID
	 */
	public String getStationId () {
		if ( this.stationIdList == null ) {
			return null;
		}
		else if ( this.stationIdList.size() == 1 ) {
			return this.stationIdList.get(0);
		}
		else {
			// For now return null.
			// May need to implement a specific exception.
			return null;
		}
	}

	/**
	 * Return the datastream metadata station ID list.
	 * @return the datastream metadata station ID list. 
	 */
	public List<String> getStationIdList () {
		return this.stationIdList;
	}

	/**
	 * Return the datastream metadata status.
	 * @return the datastream metadata status. 
	 */
	public String getStatus () {
		return this.status;
	}
	
	/**
	 * Return the datastream metadata table.
	 * @return the datastream metadata table. 
	 */
	public String getTable () {
		return this.table;
	}
	
	/**
	 * Return the datastream metadata version.
	 * @return the datastream metadata version. 
	 */
	public Integer getVersion () {
		return this.version;
	}

}