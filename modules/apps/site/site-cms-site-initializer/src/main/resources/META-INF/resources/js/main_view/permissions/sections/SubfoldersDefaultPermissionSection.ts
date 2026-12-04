/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	Action,
	ActionsMap,
	DefaultAssetTypes,
	RoleSelectedActions,
} from '../../default_permission/DefaultPermissionTypes';
import {PermissionsSection} from '../PermissionsPageConfig';
import {DefaultPermissionsLoader} from '../createDefaultPermissionsLoader';

export default class SubfoldersDefaultPermissionSection
	implements PermissionsSection
{
	readonly actions: Action[];
	readonly key = 'subfolders';
	readonly label = Liferay.Language.get('subfolders');

	private readonly loadDefaultPermissions: DefaultPermissionsLoader;

	constructor(
		actions: ActionsMap,
		loadDefaultPermissions: DefaultPermissionsLoader
	) {
		this.actions = actions[DefaultAssetTypes.OBJECT_ENTRY_FOLDERS] || [];
		this.loadDefaultPermissions = loadDefaultPermissions;
	}

	async loadValues(): Promise<RoleSelectedActions> {
		const defaultPermissions = await this.loadDefaultPermissions();

		return defaultPermissions[DefaultAssetTypes.OBJECT_ENTRY_FOLDERS] || {};
	}
}
