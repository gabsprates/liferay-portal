/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {OBJECT_ENTRY_FOLDER_CLASS_NAME} from '../../common/utils/constants';
import {ActionsMap} from '../default_permission/DefaultPermissionTypes';
import {
	DefaultSection,
	OWN_PERMISSIONS,
	PermissionsPageConfig,
	PermissionsSection,
} from './PermissionsPageConfig';
import createDefaultPermissionsLoader, {
	DefaultPermissionsLoader,
} from './createDefaultPermissionsLoader';
import ContentsDefaultPermissionSection from './sections/ContentsDefaultPermissionSection';
import FilesDefaultPermissionSection from './sections/FilesDefaultPermissionSection';
import FolderOwnPermissionSection from './sections/FolderOwnPermissionSection';
import SubfoldersDefaultPermissionSection from './sections/SubfoldersDefaultPermissionSection';

function getDefaultSection(
	actions: ActionsMap,
	defaultSection: DefaultSection,
	loadDefaultPermissions: DefaultPermissionsLoader
): PermissionsSection {
	if (defaultSection === 'contents') {
		return new ContentsDefaultPermissionSection(
			actions,
			loadDefaultPermissions
		);
	}

	if (defaultSection === 'files') {
		return new FilesDefaultPermissionSection(
			actions,
			loadDefaultPermissions
		);
	}

	return new SubfoldersDefaultPermissionSection(
		actions,
		loadDefaultPermissions
	);
}

function getOwnSection(
	actions: ActionsMap,
	className: string,
	classPK: number
): PermissionsSection {
	if (className === OBJECT_ENTRY_FOLDER_CLASS_NAME) {
		return new FolderOwnPermissionSection(actions, classPK);
	}

	return {
		actions: [],
		key: OWN_PERMISSIONS,
		label: Liferay.Language.get('permissions'),
	};
}

export default function getPermissionsPageConfig({
	actions,
	classExternalReferenceCode,
	className,
	classPK,
	defaultSections,
}: {
	actions: ActionsMap;
	classExternalReferenceCode: string;
	className: string;
	classPK: number;
	defaultSections: DefaultSection[];
}): PermissionsPageConfig {
	const loadDefaultPermissions = createDefaultPermissionsLoader({
		classExternalReferenceCode,
		className,
	});

	return {
		sections: [
			getOwnSection(actions, className, classPK),
			...defaultSections.map((defaultSection) =>
				getDefaultSection(
					actions,
					defaultSection,
					loadDefaultPermissions
				)
			),
		],
	};
}
