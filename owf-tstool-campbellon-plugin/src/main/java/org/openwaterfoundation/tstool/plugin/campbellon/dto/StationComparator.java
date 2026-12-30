// StationComparator - class to sort Station data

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

import java.util.Comparator;

/**
 * Comparator for Collections.sort to sort Station, currently by name.
 */
public class StationComparator implements Comparator<Station> {

	/**
	 * Constructor.
	 */
	public StationComparator () {
	}
	
	/**
	 * If stationA is < stationB, return -1.
	 * If stationA = stationB, return 0.
	 * If stationA is > stationB, return 1
	 */
	public int compare(Station stationA, Station stationB) {
		String nameA = stationA.getMetadata().getName();
		String nameB = stationB.getMetadata().getName();

		return nameA.compareTo(nameB);
	}
}
